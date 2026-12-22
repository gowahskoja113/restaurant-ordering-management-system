package com.roms.backend.food.dto;

import com.roms.backend.food.entity.Food;
import com.roms.backend.food.entity.FoodStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record FoodResponse(
        Long id,
        String name,
        String description,
        BigDecimal price,
        String imageUrl,
        Long categoryId,
        String categoryName,
        FoodStatus status,
        Instant createdAt,
        Instant updatedAt
) {

    public static FoodResponse from(Food food) {
        return new FoodResponse(food.getId(), food.getName(), food.getDescription(), food.getPrice(),
                food.getImageUrl(), food.getCategory().getId(), food.getCategory().getName(), food.getStatus(),
                food.getCreatedAt(), food.getUpdatedAt());
    }
}
