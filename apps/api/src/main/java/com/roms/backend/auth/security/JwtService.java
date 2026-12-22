package com.roms.backend.auth.security;

import com.roms.backend.common.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private static final String VERSION_CLAIM = "ver";

    private final SecretKey key;
    private final long expirationMillis;

    public JwtService(AppProperties properties) {
        // Ném lỗi ngay khi khởi động nếu secret ngắn hơn 256 bit
        this.key = Keys.hmacShaKeyFor(properties.jwt().secret().getBytes(StandardCharsets.UTF_8));
        this.expirationMillis = properties.jwt().expiration();
    }

    public String generateToken(StaffPrincipal principal) {
        Instant now = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(principal.username())
                .claim(VERSION_CLAIM, principal.tokenVersion())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expirationMillis)))
                .signWith(key)
                .compact();
    }

    /** @throws io.jsonwebtoken.JwtException nếu token sai chữ ký, sai định dạng hoặc hết hạn */
    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public static int tokenVersion(Claims claims) {
        Integer version = claims.get(VERSION_CLAIM, Integer.class);
        return version == null ? -1 : version;
    }
}
