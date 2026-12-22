package com.roms.backend.food.controller;

import com.roms.backend.common.response.ApiResponse;
import com.roms.backend.common.response.PageResponse;
import com.roms.backend.food.dto.FoodRequest;
import com.roms.backend.food.dto.FoodResponse;
import com.roms.backend.food.dto.FoodStatusRequest;
import com.roms.backend.food.service.FoodService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Foods")
@RestController
@RequiredArgsConstructor
public class FoodController {

    private final FoodService foodService;

    @GetMapping("/api/foods")
    ApiResponse<PageResponse<FoodResponse>> search(@RequestParam(required = false) Long categoryId,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(foodService.search(categoryId, keyword, true, page, size));
    }

    /** Gồm cả món thuộc danh mục đã ngừng hoạt động. */
    @GetMapping("/api/admin/foods")
    @PreAuthorize("hasRole('ADMIN')")
    ApiResponse<PageResponse<FoodResponse>> searchAll(@RequestParam(required = false) Long categoryId,
                                                      @RequestParam(required = false) String keyword,
                                                      @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(foodService.search(categoryId, keyword, false, page, size));
    }

    @GetMapping("/api/foods/{id}")
    ApiResponse<FoodResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(foodService.getById(id));
    }

    @PostMapping("/api/foods")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<FoodResponse> create(@Valid @RequestBody FoodRequest request) {
        return ApiResponse.ok(foodService.create(request));
    }

    @PutMapping("/api/foods/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    ApiResponse<FoodResponse> update(@PathVariable Long id, @Valid @RequestBody FoodRequest request) {
        return ApiResponse.ok(foodService.update(id, request));
    }

    @PatchMapping("/api/foods/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    ApiResponse<FoodResponse> changeStatus(@PathVariable Long id, @Valid @RequestBody FoodStatusRequest request) {
        return ApiResponse.ok(foodService.changeStatus(id, request.status()));
    }

    @PostMapping(value = "/api/foods/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    ApiResponse<FoodResponse> uploadImage(@PathVariable Long id, @RequestParam MultipartFile file) {
        return ApiResponse.ok(foodService.uploadImage(id, file));
    }

    @DeleteMapping("/api/foods/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    ApiResponse<Void> delete(@PathVariable Long id) {
        foodService.delete(id);
        return ApiResponse.ok(null);
    }
}
