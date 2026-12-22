package com.roms.backend.payment.service;

import com.roms.backend.common.exception.BusinessException;
import com.roms.backend.common.exception.ResourceNotFoundException;
import com.roms.backend.common.response.PageResponse;
import com.roms.backend.common.util.QueryUtils;
import com.roms.backend.notification.entity.EventType;
import com.roms.backend.notification.service.NotificationService;
import com.roms.backend.order.dto.OrderResponse;
import com.roms.backend.order.entity.Order;
import com.roms.backend.order.entity.OrderStatus;
import com.roms.backend.order.repository.OrderRepository;
import com.roms.backend.payment.dto.BillResponse;
import com.roms.backend.payment.dto.CreatePaymentRequest;
import com.roms.backend.payment.dto.PaymentResponse;
import com.roms.backend.payment.entity.Payment;
import com.roms.backend.payment.entity.PaymentMethod;
import com.roms.backend.payment.entity.PaymentStatus;
import com.roms.backend.payment.repository.PaymentRepository;
import com.roms.backend.table.entity.TableSession;
import com.roms.backend.table.service.TableSessionService;
import com.roms.backend.user.entity.User;
import com.roms.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final TableSessionService sessionService;
    private final UserService userService;
    private final NotificationService notificationService;
    private final PayOsClient payOsClient;

    // ---------------------------------------------------------------- Xem

    public BillResponse getBill(Long tableId) {
        TableSession session = sessionService.getActiveByTableId(tableId);
        List<Order> orders = billableOrders(session);
        return new BillResponse(tableId, session.getTable().getTableNumber(), session.getStartedAt(),
                orders.stream().map(OrderResponse::from).toList(), total(orders), isPayable(orders),
                payOsClient.isConfigured(),
                findPending(session).map(PaymentResponse::from).orElse(null));
    }

    public PaymentResponse getById(Long id) {
        return PaymentResponse.from(paymentRepository.findById(id).orElseThrow(PaymentService::notFound));
    }

    public PageResponse<PaymentResponse> search(PaymentStatus status, PaymentMethod method, int page, int size) {
        Specification<Payment> spec = (root, query, cb) -> cb.and(
                status == null ? cb.conjunction() : cb.equal(root.get("status"), status),
                method == null ? cb.conjunction() : cb.equal(root.get("method"), method));
        return PageResponse.from(paymentRepository
                .findAll(spec, QueryUtils.page(page, size, Sort.by(Sort.Direction.DESC, "id")))
                .map(PaymentResponse::from));
    }

    public Optional<PaymentResponse> getPending(TableSession session) {
        return findPending(session).map(PaymentResponse::from);
    }

    public boolean isOnlinePaymentEnabled() {
        return payOsClient.isConfigured();
    }

    // ---------------------------------------------------------------- Tạo

    @Transactional
    public PaymentResponse createByStaff(CreatePaymentRequest request) {
        sessionService.lockTable(request.tableId());
        TableSession session = sessionService.getActiveByTableId(request.tableId());
        Optional<Payment> pending = findPending(session);
        if (pending.isPresent()) {
            if (pending.get().getMethod() == request.method()) {
                return PaymentResponse.from(pending.get());
            }
            cancelPending(pending.get());
        }
        return PaymentResponse.from(create(session, request.method()));
    }

    /** Khách tự thanh toán online từ điện thoại. */
    @Transactional
    public PaymentResponse createByGuest(String guestToken) {
        TableSession session = sessionService.lockActiveByGuestToken(guestToken);
        Payment payment = findPending(session).orElseGet(() -> create(session, PaymentMethod.PAYOS));
        if (payment.getMethod() != PaymentMethod.PAYOS) {
            throw BusinessException.conflict("Nhân viên đang xử lý thanh toán cho bàn này");
        }
        return PaymentResponse.from(payment);
    }

    private Payment create(TableSession session, PaymentMethod method) {
        List<Order> orders = billableOrders(session);
        if (orders.isEmpty()) {
            throw BusinessException.conflict("Bàn chưa có order nào để thanh toán");
        }
        if (!isPayable(orders)) {
            throw BusinessException.conflict("Còn món chưa phục vụ xong, chưa thể thanh toán");
        }
        Payment payment = Payment.builder().session(session).amount(total(orders)).method(method).build();
        if (method == PaymentMethod.PAYOS) {
            if (!payOsClient.isConfigured()) {
                throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "Quán chưa hỗ trợ thanh toán online");
            }
            // Phải là số, duy nhất trong tài khoản PayOS và không vượt quá 2^53
            long code = System.currentTimeMillis() * 1000 + ThreadLocalRandom.current().nextInt(1000);
            PayOsClient.PaymentLink link = payOsClient.createLink(code, payment.getAmount().longValueExact(),
                    "ROMS" + session.getId());
            payment.setProviderOrderCode(code);
            payment.setCheckoutUrl(link.checkoutUrl());
            payment.setQrCode(link.qrCode());
        }
        paymentRepository.save(payment);
        session.setPaymentInProgress(true);
        sessionService.refreshTableStatus(session);
        publish(EventType.PAYMENT_CREATED, session, "đang chờ thanh toán");
        return payment;
    }

    // ---------------------------------------------------------------- Xác nhận / hủy

    @Transactional
    public PaymentResponse confirmCash(Long id, Long staffId) {
        Payment payment = lockPayment(id);
        if (payment.getMethod() != PaymentMethod.CASH) {
            throw BusinessException.badRequest("Thanh toán online do PayOS xác nhận, không thể xác nhận tay");
        }
        if (payment.getStatus() == PaymentStatus.PAID) {
            return PaymentResponse.from(payment);
        }
        if (payment.getStatus() == PaymentStatus.CANCELLED) {
            throw BusinessException.conflict("Thanh toán này đã bị hủy");
        }
        settle(payment, userService.getEntity(staffId));
        return PaymentResponse.from(payment);
    }

    /** Hủy để khách gọi thêm món hoặc đổi phương thức. */
    @Transactional
    public PaymentResponse cancel(Long id) {
        Payment payment = lockPayment(id);
        if (payment.getStatus() == PaymentStatus.PAID) {
            throw BusinessException.conflict("Thanh toán đã hoàn tất, không thể hủy");
        }
        if (payment.getStatus() == PaymentStatus.PENDING) {
            cancelPending(payment);
        }
        return PaymentResponse.from(payment);
    }

    private void cancelPending(Payment payment) {
        if (payment.getMethod() == PaymentMethod.PAYOS) {
            // Phải hủy link trước: nếu không khách vẫn có thể chuyển khoản vào payment đã bỏ
            payOsClient.cancel(payment.getProviderOrderCode());
        }
        markCancelled(payment);
    }

    private void markCancelled(Payment payment) {
        payment.setStatus(PaymentStatus.CANCELLED);
        payment.getSession().setPaymentInProgress(false);
        // Flush ngay: Hibernate chạy INSERT trước UPDATE, sẽ vướng unique index "một payment PENDING mỗi lượt"
        paymentRepository.saveAndFlush(payment);
        sessionService.refreshTableStatus(payment.getSession());
        publish(EventType.PAYMENT_CANCELLED, payment.getSession(), "đã hủy thanh toán");
    }

    // ---------------------------------------------------------------- PayOS

    @Transactional
    public void handleWebhook(JsonNode payload) {
        if (!payOsClient.isValidWebhook(payload)) {
            throw BusinessException.badRequest("Chữ ký không hợp lệ");
        }
        JsonNode data = payload.path("data");
        if (!"00".equals(data.path("code").asString(""))) {
            return;
        }
        long orderCode = data.path("orderCode").asLong();
        // Khi đăng ký webhook, PayOS gửi thử một orderCode không tồn tại và chờ HTTP 200
        paymentRepository.findByProviderOrderCode(orderCode).map(Payment::getId).ifPresentOrElse(
                id -> confirmOnline(id, data.path("amount").asLong()),
                () -> log.info("Ignore PayOS webhook of unknown orderCode {}", orderCode));
    }

    /**
     * Hỏi thẳng PayOS trạng thái mới nhất. Dùng khi khách quay về từ trang thanh toán và khi chạy local,
     * nơi PayOS không gọi được webhook.
     */
    @Transactional
    public PaymentResponse syncByProviderCode(Long providerOrderCode) {
        Long id = paymentRepository.findByProviderOrderCode(providerOrderCode).map(Payment::getId)
                .orElseThrow(PaymentService::notFound);
        return sync(id);
    }

    @Transactional
    public PaymentResponse sync(Long id) {
        Payment payment = lockPayment(id);
        if (payment.getMethod() == PaymentMethod.PAYOS && payment.getStatus() == PaymentStatus.PENDING) {
            PayOsClient.PaymentInfo info = payOsClient.getInfo(payment.getProviderOrderCode());
            switch (info.status()) {
                case "PAID" -> confirmOnline(id, info.amountPaid());
                case "CANCELLED", "EXPIRED" -> markCancelled(payment);
                default -> {
                }
            }
        }
        return PaymentResponse.from(payment);
    }

    private void confirmOnline(Long id, long amountPaid) {
        Payment payment = lockPayment(id);
        if (payment.getStatus() == PaymentStatus.PAID) {
            return;
        }
        // Tiền đã vào nhưng không khớp với bill hiện tại: để nhân viên đối soát, không tự đóng bàn
        if (payment.getStatus() != PaymentStatus.PENDING
                || payment.getAmount().compareTo(BigDecimal.valueOf(amountPaid)) > 0) {
            log.error("PayOS payment {} needs manual reconciliation: status={}, expected={}, received={}",
                    id, payment.getStatus(), payment.getAmount(), amountPaid);
            return;
        }
        settle(payment, null);
    }

    // ---------------------------------------------------------------- Helpers

    /** Đã nhận đủ tiền: hoàn tất mọi order, đóng lượt, trả bàn. */
    private void settle(Payment payment, User confirmedBy) {
        TableSession session = payment.getSession();
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(Instant.now());
        payment.setConfirmedBy(confirmedBy);
        billableOrders(session).forEach(order -> order.transitionTo(OrderStatus.COMPLETED));
        sessionService.close(session);
        publish(EventType.PAYMENT_COMPLETED, session, "đã thanh toán xong");
    }

    private Payment lockPayment(Long id) {
        Long tableId = paymentRepository.findTableIdByPaymentId(id).orElseThrow(PaymentService::notFound);
        sessionService.lockTable(tableId);
        return paymentRepository.findById(id).orElseThrow(PaymentService::notFound);
    }

    private Optional<Payment> findPending(TableSession session) {
        return paymentRepository.findBySessionIdAndStatus(session.getId(), PaymentStatus.PENDING);
    }

    private List<Order> billableOrders(TableSession session) {
        return orderRepository.findBySessionIdOrderById(session.getId()).stream()
                .filter(order -> order.getStatus() != OrderStatus.CANCELLED).toList();
    }

    private static boolean isPayable(List<Order> orders) {
        return !orders.isEmpty() && orders.stream().allMatch(order -> order.getStatus() == OrderStatus.SERVED);
    }

    private static BigDecimal total(List<Order> orders) {
        return orders.stream().map(Order::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void publish(EventType type, TableSession session, String text) {
        notificationService.publish(type, "Bàn " + session.getTable().getTableNumber() + " " + text, session, null);
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Không tìm thấy thanh toán");
    }
}
