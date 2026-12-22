package com.roms.backend.auth.dto;

import com.roms.backend.user.dto.UserResponse;

public record LoginResponse(String accessToken, String tokenType, UserResponse user) {
}
