package com.roms.backend.table.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TableRequest(
        @NotBlank(message = "Vui lòng nhập số bàn") @Size(max = 20, message = "Số bàn tối đa 20 ký tự")
        String tableNumber,
        @NotNull(message = "Vui lòng nhập số chỗ")
        @Min(value = 1, message = "Số chỗ phải từ 1") @Max(value = 100, message = "Số chỗ tối đa 100")
        Integer capacity
) {
}
