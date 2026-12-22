package com.roms.backend.category.dto;

import com.roms.backend.category.entity.Category;
import com.roms.backend.category.entity.CategoryStatus;

public record CategoryResponse(Long id, String name, String description, CategoryStatus status) {

    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getDescription(),
                category.getStatus());
    }
}
