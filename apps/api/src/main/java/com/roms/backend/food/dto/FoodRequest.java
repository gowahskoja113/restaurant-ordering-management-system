package com.roms.backend.food.dto;

import com.roms.backend.food.entity.FoodStatus;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record FoodRequest(
        @NotBlank(message = "Vui lòng nhập tên món") @Size(max = 150, message = "Tên tối đa 150 ký tự")
        String name,
        @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự")
        String description,
        // VND không có phần lẻ; PayOS cũng chỉ nhận số nguyên
        @NotNull(message = "Vui lòng nhập giá") @Positive(message = "Giá phải lớn hơn 0")
        @Digits(integer = 9, fraction = 0, message = "Giá phải là số nguyên, tối đa 9 chữ số")
        BigDecimal price,
        @Size(max = 500, message = "Link ảnh tối đa 500 ký tự")
        @Pattern(regexp = "(https?://.+)?", message = "Link ảnh phải bắt đầu bằng http:// hoặc https://")
        String imageUrl,
        @NotNull(message = "Vui lòng chọn danh mục")
        Long categoryId,
        @NotNull(message = "Vui lòng chọn trạng thái")
        FoodStatus status
) {
}
