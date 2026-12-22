package com.roms.backend.payment.dto;

import com.roms.backend.payment.entity.PaymentMethod;
import jakarta.validation.constraints.NotNull;

public record CreatePaymentRequest(
        @NotNull(message = "Vui lòng chọn bàn") Long tableId,
        @NotNull(message = "Vui lòng chọn phương thức") PaymentMethod method
) {
}
