package com.roms.backend.auth.security;

import com.roms.backend.auth.repository.RevokedTokenRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Xác thực header "Authorization: Bearer ...", dùng chung cho REST và WebSocket. */
@Component
@RequiredArgsConstructor
public class TokenAuthenticator {

    private static final String PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final StaffDetailsService staffDetailsService;
    private final RevokedTokenRepository revokedTokenRepository;

    /**
     * User được đọc lại từ DB mỗi lần, nên khóa tài khoản, đổi quyền hay đổi mật khẩu có hiệu lực ngay
     * thay vì phải chờ token hết hạn.
     */
    public Optional<Authentication> authenticate(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith(PREFIX)) {
            return Optional.empty();
        }
        try {
            Claims claims = jwtService.parse(authorizationHeader.substring(PREFIX.length()));
            StaffPrincipal principal = staffDetailsService.loadUserByUsername(claims.getSubject());
            if (!principal.active()
                    || principal.tokenVersion() != JwtService.tokenVersion(claims)
                    || revokedTokenRepository.existsById(claims.getId())) {
                return Optional.empty();
            }
            return Optional.of(UsernamePasswordAuthenticationToken.authenticated(
                    principal, claims, principal.getAuthorities()));
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException ex) {
            return Optional.empty();
        }
    }
}
