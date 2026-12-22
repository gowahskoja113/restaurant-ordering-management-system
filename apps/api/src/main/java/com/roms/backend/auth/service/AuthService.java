package com.roms.backend.auth.service;

import com.roms.backend.auth.dto.LoginRequest;
import com.roms.backend.auth.dto.LoginResponse;
import com.roms.backend.auth.entity.RevokedToken;
import com.roms.backend.auth.repository.RevokedTokenRepository;
import com.roms.backend.auth.security.JwtService;
import com.roms.backend.auth.security.StaffPrincipal;
import com.roms.backend.user.service.UserService;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserService userService;
    private final RevokedTokenRepository revokedTokenRepository;

    public LoginResponse login(LoginRequest request) {
        StaffPrincipal principal = (StaffPrincipal) authenticationManager
                .authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                        request.username().trim(), request.password()))
                .getPrincipal();
        return new LoginResponse(jwtService.generateToken(principal), "Bearer", userService.getById(principal.id()));
    }

    @Transactional
    public void logout(Claims claims) {
        revokedTokenRepository.deleteExpired(Instant.now());
        revokedTokenRepository.save(new RevokedToken(claims.getId(), claims.getExpiration().toInstant()));
    }
}
