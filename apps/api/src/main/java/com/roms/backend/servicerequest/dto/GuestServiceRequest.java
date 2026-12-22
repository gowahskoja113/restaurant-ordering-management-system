package com.roms.backend.servicerequest.dto;

import com.roms.backend.servicerequest.entity.RequestType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record GuestServiceRequest(
        @NotBlank(message = "Thiếu mã lượt phục vụ") String sessionToken,
        @NotNull(message = "Thiếu loại yêu cầu") RequestType type
) {
}
