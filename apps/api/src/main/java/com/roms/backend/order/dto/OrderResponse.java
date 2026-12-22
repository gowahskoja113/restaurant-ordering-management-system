package com.roms.backend.order.dto;

import com.roms.backend.order.entity.Order;
import com.roms.backend.order.entity.OrderStatus;
import com.roms.backend.table.entity.DiningTable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** @param createdByName tên waiter đặt giúp, null nếu khách tự đặt */
public record OrderResponse(
        Long id,
        Long orderCode,
        Long tableId,
        String tableNumber,
        OrderStatus status,
        List<OrderItemResponse> items,
        BigDecimal totalAmount,
        String note,
        String cancelReason,
        String createdByName,
        Instant createdAt,
        Instant updatedAt
) {

    public static OrderResponse from(Order order) {
        DiningTable table = order.getSession().getTable();
        return new OrderResponse(order.getId(), order.getOrderCode(), table.getId(), table.getTableNumber(),
                order.getStatus(), order.getItems().stream().map(OrderItemResponse::from).toList(),
                order.getTotalAmount(), order.getNote(), order.getCancelReason(),
                order.getCreatedBy() == null ? null : order.getCreatedBy().getFullName(),
                order.getCreatedAt(), order.getUpdatedAt());
    }
}
