package com.roms.backend.food.dto;

import com.roms.backend.food.entity.FoodStatus;
import jakarta.validation.constraints.NotNull;

public record FoodStatusRequest(@NotNull(message = "Vui lòng chọn trạng thái") FoodStatus status) {
}
