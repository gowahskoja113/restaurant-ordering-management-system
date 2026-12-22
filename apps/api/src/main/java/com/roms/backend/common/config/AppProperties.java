package com.roms.backend.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

import java.time.ZoneId;

@ConfigurationProperties("app")
public record AppProperties(
        String frontendUrl,
        ZoneId timezone,
        Jwt jwt,
        Admin admin,
        Seed seed,
        Cloudinary cloudinary,
        PayOs payos
) {

    /** @param expiration thời gian sống của token, tính bằng mili giây */
    public record Jwt(String secret, long expiration) {
    }

    public record Admin(String username, String password) {
    }

    public record Seed(boolean demoData) {
    }

    public record Cloudinary(String cloudName, String apiKey, String apiSecret) {
        public boolean isConfigured() {
            return StringUtils.hasText(cloudName) && StringUtils.hasText(apiKey) && StringUtils.hasText(apiSecret);
        }
    }

    public record PayOs(String clientId, String apiKey, String checksumKey, String returnUrl, String cancelUrl) {
        public boolean isConfigured() {
            return StringUtils.hasText(clientId) && StringUtils.hasText(apiKey) && StringUtils.hasText(checksumKey);
        }
    }
}
