package com.roms.backend.user.dto;

import com.roms.backend.user.entity.Role;
import com.roms.backend.user.entity.RoleName;
import com.roms.backend.user.entity.User;
import com.roms.backend.user.entity.UserStatus;

import java.time.Instant;
import java.util.List;

public record UserResponse(
        Long id,
        String username,
        String fullName,
        String email,
        String phone,
        UserStatus status,
        List<RoleName> roles,
        Instant createdAt
) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getFullName(), user.getEmail(),
                user.getPhone(), user.getStatus(),
                user.getRoles().stream().map(Role::getName).sorted().toList(), user.getCreatedAt());
    }
}
