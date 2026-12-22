package com.roms.backend.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

/** @param clientRequestId do client sinh, giữ nguyên khi gửi lại để không tạo trùng order */
public record GuestOrderRequest(
        @NotBlank(message = "Thiếu mã lượt phục vụ") String sessionToken,
        @NotNull(message = "Thiếu clientRequestId") UUID clientRequestId,
        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự") String note,
        @NotEmpty(message = "Giỏ hàng đang trống") @Size(max = 50, message = "Tối đa 50 dòng món mỗi order")
        List<@Valid @NotNull OrderItemRequest> items
) {
}
