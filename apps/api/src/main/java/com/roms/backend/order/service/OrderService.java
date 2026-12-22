package com.roms.backend.order.service;

import com.roms.backend.auth.security.StaffPrincipal;
import com.roms.backend.common.config.AppProperties;
import com.roms.backend.common.exception.BusinessException;
import com.roms.backend.common.exception.ResourceNotFoundException;
import com.roms.backend.common.response.PageResponse;
import com.roms.backend.common.util.QueryUtils;
import com.roms.backend.food.entity.Food;
import com.roms.backend.food.service.FoodService;
import com.roms.backend.notification.entity.EventType;
import com.roms.backend.notification.service.NotificationService;
import com.roms.backend.order.dto.GuestOrderRequest;
import com.roms.backend.order.dto.OrderFilter;
import com.roms.backend.order.dto.OrderItemRequest;
import com.roms.backend.order.dto.OrderItemStatusRequest;
import com.roms.backend.order.dto.OrderResponse;
import com.roms.backend.order.dto.OrderStatusRequest;
import com.roms.backend.order.dto.StaffOrderRequest;
import com.roms.backend.order.entity.Order;
import com.roms.backend.order.entity.OrderItem;
import com.roms.backend.order.entity.OrderStatus;
import com.roms.backend.order.repository.OrderRepository;
import com.roms.backend.table.entity.SessionStatus;
import com.roms.backend.table.entity.TableSession;
import com.roms.backend.table.service.TableSessionService;
import com.roms.backend.user.entity.RoleName;
import com.roms.backend.user.entity.User;
import com.roms.backend.user.service.UserService;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final TableSessionService sessionService;
    private final FoodService foodService;
    private final UserService userService;
    private final NotificationService notificationService;
    private final AppProperties properties;

    // ---------------------------------------------------------------- Tạo order

    @Transactional
    public OrderResponse createGuestOrder(GuestOrderRequest request) {
        TableSession session = sessionService.lockByGuestToken(request.sessionToken());
        return findDuplicate(request.clientRequestId(), session.getTable().getId())
                .orElseGet(() -> place(session, null, request.clientRequestId(), request.note(), request.items()));
    }

    /** Waiter đặt giúp khách; bàn trống thì mở lượt mới. */
    @Transactional
    public OrderResponse createStaffOrder(StaffOrderRequest request, Long staffId) {
        sessionService.lockTable(request.tableId());
        return findDuplicate(request.clientRequestId(), request.tableId())
                .orElseGet(() -> place(sessionService.getOrCreateActiveSession(request.tableId()),
                        userService.getEntity(staffId), request.clientRequestId(), request.note(), request.items()));
    }

    /** Bàn đã bị khóa nên hai request trùng nhau chạy tuần tự, request sau thấy được order của request trước. */
    private Optional<OrderResponse> findDuplicate(UUID clientRequestId, Long tableId) {
        return orderRepository.findByClientRequestId(clientRequestId.toString()).map(order -> {
            if (!order.getSession().getTable().getId().equals(tableId)) {
                throw BusinessException.conflict("clientRequestId đã được sử dụng");
            }
            return OrderResponse.from(order);
        });
    }

    private OrderResponse place(TableSession session, User createdBy, UUID clientRequestId, String note,
                                List<OrderItemRequest> items) {
        TableSessionService.requireActive(session);
        if (session.isPaymentInProgress()) {
            throw BusinessException.conflict("Bàn đang thanh toán, không thể gọi thêm món");
        }
        Order order = Order.builder()
                .session(session)
                .createdBy(createdBy)
                .clientRequestId(clientRequestId.toString())
                .note(trimToNull(note))
                .build();
        for (OrderItemRequest item : items) {
            if (item.quantity() <= 0) {
                throw BusinessException.badRequest("Số lượng phải lớn hơn 0");
            }
            Food food = foodService.getAvailableFood(item.foodId());
            order.addItem(OrderItem.builder()
                    .food(food)
                    .foodName(food.getName())
                    .unitPrice(food.getPrice())
                    .quantity(item.quantity())
                    .note(trimToNull(item.note()))
                    .build());
        }
        order.setOrderCode(orderRepository.nextOrderCode());
        orderRepository.save(order);
        sessionService.refreshTableStatus(session);
        publish(EventType.NEW_ORDER, order, "có order mới #" + order.getOrderCode());
        return OrderResponse.from(order);
    }

    // ---------------------------------------------------------------- Đổi trạng thái

    @Transactional
    public OrderResponse changeStatus(Long id, OrderStatusRequest request, StaffPrincipal actor) {
        OrderStatus next = request.status();
        requireRole(actor, next);
        Order order = lockOrder(id);
        order.transitionTo(next);
        if (next == OrderStatus.CANCELLED) {
            order.setCancelReason(trimToNull(request.reason()));
        }
        sessionService.refreshTableStatus(order.getSession());
        publishStatus(order);
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse changeItemStatus(Long id, Long itemId, OrderItemStatusRequest request, StaffPrincipal actor) {
        OrderStatus roleTarget = switch (request.status()) {
            case READY -> OrderStatus.READY;
            case SERVED -> OrderStatus.SERVED;
            default -> throw BusinessException.badRequest("Chỉ có thể chuyển món sang READY hoặc SERVED");
        };
        requireRole(actor, roleTarget);
        Order order = lockOrder(id);
        OrderStatus before = order.getStatus();
        boolean ready = roleTarget == OrderStatus.READY;
        OrderItem item = ready ? order.markItemReady(itemId) : order.markItemServed(itemId);
        sessionService.refreshTableStatus(order.getSession());
        if (order.getStatus() != before) {
            publishStatus(order);
        } else {
            publish(ready ? EventType.ITEM_READY : EventType.ITEM_SERVED, order,
                    item.getQuantity() + "x " + item.getFoodName() + (ready ? " đã xong" : " đã phục vụ"));
        }
        return OrderResponse.from(order);
    }

    /** Bếp quản lý việc chế biến, waiter quản lý việc phục vụ, COMPLETED chỉ đến từ thanh toán. */
    private void requireRole(StaffPrincipal actor, OrderStatus next) {
        boolean allowed = switch (next) {
            case CONFIRMED, PREPARING, READY -> actor.hasAnyRole(RoleName.KITCHEN, RoleName.ADMIN);
            case SERVED -> actor.hasAnyRole(RoleName.WAITER, RoleName.ADMIN);
            case CANCELLED -> true;
            case PENDING, COMPLETED -> throw BusinessException.badRequest("Không thể chuyển order sang " + next);
        };
        if (!allowed) {
            throw new AccessDeniedException("Role cannot move order to " + next);
        }
    }

    private Order lockOrder(Long id) {
        Long tableId = orderRepository.findTableIdByOrderId(id).orElseThrow(OrderService::notFound);
        sessionService.lockTable(tableId);
        return orderRepository.findById(id).orElseThrow(OrderService::notFound);
    }

    private void publishStatus(Order order) {
        String code = "order #" + order.getOrderCode();
        switch (order.getStatus()) {
            case CONFIRMED -> publish(EventType.ORDER_CONFIRMED, order, "bếp đã nhận " + code);
            case PREPARING -> publish(EventType.ORDER_PREPARING, order, "bếp đang làm " + code);
            case READY -> publish(EventType.ORDER_READY, order, code + " đã xong, mang ra cho khách");
            case SERVED -> publish(EventType.ORDER_SERVED, order, code + " đã phục vụ");
            case CANCELLED -> publish(EventType.ORDER_CANCELLED, order, code + " đã bị hủy");
            default -> throw new IllegalStateException("Unexpected status " + order.getStatus());
        }
    }

    private void publish(EventType type, Order order, String text) {
        notificationService.publish(type,
                "Bàn " + order.getSession().getTable().getTableNumber() + ": " + text, order.getSession(), order);
    }

    // ---------------------------------------------------------------- Xem order

    public List<OrderResponse> getBySession(Long sessionId) {
        return orderRepository.findBySessionIdOrderById(sessionId).stream().map(OrderResponse::from).toList();
    }

    public OrderResponse getById(Long id, StaffPrincipal actor) {
        Order order = orderRepository.findById(id).orElseThrow(OrderService::notFound);
        if (!actor.hasAnyRole(RoleName.ADMIN)
                && !order.getSession().isActive() && order.getCreatedAt().isBefore(startOfToday())) {
            throw new AccessDeniedException("Order is out of scope");
        }
        return OrderResponse.from(order);
    }

    /** Admin xem được tất cả; waiter và bếp chỉ xem order hôm nay hoặc của khách đang ngồi. */
    public PageResponse<OrderResponse> search(OrderFilter filter, boolean newestFirst, int page, int size,
                                              StaffPrincipal actor) {
        boolean admin = actor.hasAnyRole(RoleName.ADMIN);
        Specification<Order> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            Path<Instant> createdAt = root.get("createdAt");
            Path<TableSession> session = root.get("session");
            Predicate activeSession = cb.equal(session.get("status"), SessionStatus.ACTIVE);
            if (!admin) {
                predicates.add(cb.or(activeSession, cb.greaterThanOrEqualTo(createdAt, startOfToday())));
            }
            if (Boolean.TRUE.equals(filter.active())) {
                predicates.add(activeSession);
            }
            if (!CollectionUtils.isEmpty(filter.status())) {
                predicates.add(root.get("status").in(filter.status()));
            }
            if (filter.tableId() != null) {
                predicates.add(cb.equal(session.get("table").get("id"), filter.tableId()));
            }
            if (filter.code() != null) {
                predicates.add(cb.equal(root.get("orderCode"), filter.code()));
            }
            if (filter.from() != null) {
                predicates.add(cb.greaterThanOrEqualTo(createdAt, startOf(filter.from())));
            }
            if (filter.to() != null) {
                predicates.add(cb.lessThan(createdAt, startOf(filter.to().plusDays(1))));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Sort sort = Sort.by(newestFirst ? Sort.Direction.DESC : Sort.Direction.ASC, "id");
        return PageResponse.from(orderRepository.findAll(spec, QueryUtils.page(page, size, sort))
                .map(OrderResponse::from));
    }

    private Instant startOfToday() {
        return startOf(LocalDate.now(properties.timezone()));
    }

    private Instant startOf(LocalDate date) {
        return date.atStartOfDay(properties.timezone()).toInstant();
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Không tìm thấy order");
    }
}
