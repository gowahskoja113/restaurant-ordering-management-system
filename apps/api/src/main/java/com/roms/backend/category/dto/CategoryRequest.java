package com.roms.backend.category.dto;

import com.roms.backend.category.entity.CategoryStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Vui lòng nhập tên danh mục") @Size(max = 100, message = "Tên tối đa 100 ký tự")
        String name,
        @Size(max = 500, message = "Mô tả tối đa 500 ký tự")
        String description,
        @NotNull(message = "Vui lòng chọn trạng thái")
        CategoryStatus status
) {
}
