package com.roms.backend.order.entity;

import com.roms.backend.common.entity.BaseEntity;
import com.roms.backend.common.exception.BusinessException;
import com.roms.backend.common.exception.ResourceNotFoundException;
import com.roms.backend.table.entity.TableSession;
import com.roms.backend.user.entity.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "orders")
public class Order extends BaseEntity {

    @Column(name = "order_code", nullable = false, unique = true)
    private Long orderCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private TableSession session;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private OrderStatus status = OrderStatus.PENDING;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    @Builder.Default
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(length = 500)
    private String note;

    @Column(name = "cancel_reason", length = 255)
    private String cancelReason;

    /** Waiter đặt giúp; null nếu khách tự đặt. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(name = "client_request_id", nullable = false, unique = true, length = 36)
    private String clientRequestId;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    @OrderBy("id")
    @Builder.Default
    private List<OrderItem> items = new ArrayList<>();

    public void addItem(OrderItem item) {
        item.setOrder(this);
        items.add(item);
        totalAmount = totalAmount.add(item.getLineTotal());
    }

    /** Chuyển trạng thái cả order, đồng thời kéo các món theo. */
    public void transitionTo(OrderStatus next) {
        if (!status.canTransitionTo(next)) {
            throw BusinessException.conflict(
                    "Không thể chuyển order #" + orderCode + " từ " + status + " sang " + next);
        }
        status = next;
        switch (next) {
            case PREPARING -> moveItems(OrderItemStatus.PENDING, OrderItemStatus.PREPARING);
            case READY -> moveItems(OrderItemStatus.PREPARING, OrderItemStatus.READY);
            case SERVED -> moveItems(OrderItemStatus.READY, OrderItemStatus.SERVED);
            case CANCELLED -> moveItems(OrderItemStatus.PENDING, OrderItemStatus.CANCELLED);
            default -> {
            }
        }
    }

    /** Bếp xong một món. Khi mọi món đã xong thì order tự chuyển sang READY. */
    public OrderItem markItemReady(Long itemId) {
        OrderItem item = moveItem(itemId, OrderItemStatus.PREPARING, OrderItemStatus.READY);
        if (items.stream().noneMatch(i -> i.getStatus() == OrderItemStatus.PREPARING)) {
            transitionTo(OrderStatus.READY);
        }
        return item;
    }

    /** Waiter đã mang một món ra. Khi mọi món đã ra thì order tự chuyển sang SERVED. */
    public OrderItem markItemServed(Long itemId) {
        OrderItem item = moveItem(itemId, OrderItemStatus.READY, OrderItemStatus.SERVED);
        if (items.stream().allMatch(i -> i.getStatus() == OrderItemStatus.SERVED)) {
            transitionTo(OrderStatus.SERVED);
        }
        return item;
    }

    private OrderItem moveItem(Long itemId, OrderItemStatus from, OrderItemStatus to) {
        OrderItem item = items.stream().filter(i -> i.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy món trong order"));
        if (item.getStatus() != from) {
            throw BusinessException.conflict(
                    "Không thể chuyển món \"" + item.getFoodName() + "\" từ " + item.getStatus() + " sang " + to);
        }
        item.setStatus(to);
        return item;
    }

    private void moveItems(OrderItemStatus from, OrderItemStatus to) {
        items.stream().filter(item -> item.getStatus() == from).forEach(item -> item.setStatus(to));
    }
}
