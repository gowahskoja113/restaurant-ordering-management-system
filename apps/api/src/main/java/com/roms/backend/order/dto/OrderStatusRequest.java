package com.roms.backend.order.dto;

import com.roms.backend.order.entity.OrderStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** @param reason lý do, chỉ dùng khi hủy */
public record OrderStatusRequest(
        @NotNull(message = "Thiếu trạng thái") OrderStatus status,
        @Size(max = 255, message = "Lý do tối đa 255 ký tự") String reason
) {
}
