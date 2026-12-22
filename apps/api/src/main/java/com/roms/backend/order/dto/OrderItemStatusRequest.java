package com.roms.backend.order.dto;

import com.roms.backend.order.entity.OrderItemStatus;
import jakarta.validation.constraints.NotNull;

/** @param status READY (bếp) hoặc SERVED (waiter) */
public record OrderItemStatusRequest(@NotNull(message = "Thiếu trạng thái") OrderItemStatus status) {
}
