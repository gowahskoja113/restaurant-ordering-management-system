package com.roms.backend.order.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cố ý không nhận giá: backend luôn lấy giá từ DB. */
public record OrderItemRequest(
        @NotNull(message = "Thiếu món")
        Long foodId,
        @NotNull(message = "Thiếu số lượng")
        @Min(value = 1, message = "Số lượng phải lớn hơn 0") @Max(value = 99, message = "Số lượng tối đa 99")
        Integer quantity,
        @Size(max = 255, message = "Ghi chú tối đa 255 ký tự")
        String note
) {
}
