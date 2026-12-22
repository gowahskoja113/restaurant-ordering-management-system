package com.roms.backend.guest.dto;

import jakarta.validation.constraints.NotBlank;

public record GuestPaymentRequest(@NotBlank(message = "Thiếu mã lượt phục vụ") String sessionToken) {
}
