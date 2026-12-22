package com.roms.backend.user.controller;

import com.roms.backend.auth.security.StaffPrincipal;
import com.roms.backend.common.response.ApiResponse;
import com.roms.backend.common.response.PageResponse;
import com.roms.backend.user.dto.CreateUserRequest;
import com.roms.backend.user.dto.UpdateUserRequest;
import com.roms.backend.user.dto.UserResponse;
import com.roms.backend.user.entity.UserStatus;
import com.roms.backend.user.service.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Users")
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    ApiResponse<PageResponse<UserResponse>> search(@RequestParam(required = false) String keyword,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(userService.search(keyword, page, size));
    }

    @GetMapping("/{id}")
    ApiResponse<UserResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(userService.getById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        return ApiResponse.ok(userService.create(request));
    }

    @PutMapping("/{id}")
    ApiResponse<UserResponse> update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request,
                                     @AuthenticationPrincipal StaffPrincipal principal) {
        return ApiResponse.ok(userService.update(id, request, principal.id()));
    }

    @PatchMapping("/{id}/lock")
    ApiResponse<UserResponse> lock(@PathVariable Long id, @AuthenticationPrincipal StaffPrincipal principal) {
        return ApiResponse.ok(userService.changeStatus(id, UserStatus.LOCKED, principal.id()));
    }

    @PatchMapping("/{id}/unlock")
    ApiResponse<UserResponse> unlock(@PathVariable Long id, @AuthenticationPrincipal StaffPrincipal principal) {
        return ApiResponse.ok(userService.changeStatus(id, UserStatus.ACTIVE, principal.id()));
    }
}
