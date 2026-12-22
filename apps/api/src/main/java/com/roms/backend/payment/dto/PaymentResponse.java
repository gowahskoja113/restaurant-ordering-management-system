package com.roms.backend.payment.dto;

import com.roms.backend.payment.entity.Payment;
import com.roms.backend.payment.entity.PaymentMethod;
import com.roms.backend.payment.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        Long id,
        String tableNumber,
        BigDecimal amount,
        PaymentMethod method,
        PaymentStatus status,
        String checkoutUrl,
        String qrCode,
        Instant paidAt,
        String confirmedByName,
        Instant createdAt
) {

    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getSession().getTable().getTableNumber(),
                payment.getAmount(), payment.getMethod(), payment.getStatus(), payment.getCheckoutUrl(),
                payment.getQrCode(), payment.getPaidAt(),
                payment.getConfirmedBy() == null ? null : payment.getConfirmedBy().getFullName(),
                payment.getCreatedAt());
    }
}
