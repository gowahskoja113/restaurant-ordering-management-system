package com.roms.backend.auth.security;

import com.roms.backend.user.entity.RoleName;
import com.roms.backend.user.entity.User;
import com.roms.backend.user.entity.UserStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/** Nhân viên đang đăng nhập. */
public record StaffPrincipal(
        Long id,
        String username,
        String passwordHash,
        int tokenVersion,
        boolean active,
        Set<RoleName> roles
) implements UserDetails {

    public static StaffPrincipal from(User user) {
        return new StaffPrincipal(user.getId(), user.getUsername(), user.getPasswordHash(), user.getTokenVersion(),
                user.getStatus() == UserStatus.ACTIVE,
                user.getRoles().stream().map(role -> role.getName()).collect(Collectors.toUnmodifiableSet()));
    }

    public boolean hasAnyRole(RoleName... names) {
        for (RoleName name : names) {
            if (roles.contains(name)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles.stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList();
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonLocked() {
        return active;
    }
}
