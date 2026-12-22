package com.roms.backend.order.dto;

import com.roms.backend.order.entity.OrderItem;
import com.roms.backend.order.entity.OrderItemStatus;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long id,
        Long foodId,
        String foodName,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineTotal,
        String note,
        OrderItemStatus status
) {

    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(item.getId(), item.getFood().getId(), item.getFoodName(), item.getUnitPrice(),
                item.getQuantity(), item.getLineTotal(), item.getNote(), item.getStatus());
    }
}
