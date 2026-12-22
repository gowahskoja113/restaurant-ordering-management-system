package com.roms.backend.guest.dto;

import com.roms.backend.payment.entity.PaymentStatus;

public record PaymentResultResponse(PaymentStatus status) {
}
