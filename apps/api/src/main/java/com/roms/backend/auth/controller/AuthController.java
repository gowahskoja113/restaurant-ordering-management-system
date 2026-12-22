package com.roms.backend.auth.controller;

import com.roms.backend.auth.dto.LoginRequest;
import com.roms.backend.auth.dto.LoginResponse;
import com.roms.backend.auth.security.StaffPrincipal;
import com.roms.backend.auth.service.AuthService;
import com.roms.backend.common.response.ApiResponse;
import com.roms.backend.user.dto.UserResponse;
import com.roms.backend.user.service.UserService;
import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Auth")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    @PostMapping("/login")
    ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @PostMapping("/logout")
    ApiResponse<Void> logout(Authentication authentication) {
        authService.logout((Claims) authentication.getCredentials());
        return ApiResponse.ok(null);
    }

    @GetMapping("/me")
    ApiResponse<UserResponse> me(@AuthenticationPrincipal StaffPrincipal principal) {
        return ApiResponse.ok(userService.getById(principal.id()));
    }
}
