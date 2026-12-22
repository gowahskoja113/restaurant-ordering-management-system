package com.roms.backend.auth;

import com.roms.backend.auth.security.JwtService;
import com.roms.backend.auth.security.StaffPrincipal;
import com.roms.backend.common.config.AppProperties;
import com.roms.backend.user.entity.RoleName;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.ZoneId;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final StaffPrincipal WAITER =
            new StaffPrincipal(1L, "waiter", "hash", 3, true, Set.of(RoleName.WAITER));

    @Test
    void roundTrip() {
        JwtService service = service("a", 60_000);
        Claims claims = service.parse(service.generateToken(WAITER));

        assertThat(claims.getSubject()).isEqualTo("waiter");
        assertThat(claims.getId()).isNotBlank();
        assertThat(JwtService.tokenVersion(claims)).isEqualTo(3);
    }

    @Test
    void rejectsExpiredToken() {
        JwtService service = service("a", -1_000);
        String token = service.generateToken(WAITER);
        assertThatThrownBy(() -> service.parse(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void rejectsTokenSignedWithAnotherSecret() {
        String token = service("b", 60_000).generateToken(WAITER);
        assertThatThrownBy(() -> service("a", 60_000).parse(token)).isInstanceOf(JwtException.class);
    }

    private static JwtService service(String seed, long expiration) {
        return new JwtService(new AppProperties("", ZoneId.of("UTC"), new AppProperties.Jwt(seed.repeat(40), expiration),
                null, null, null, null));
    }
}
