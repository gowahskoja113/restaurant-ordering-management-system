package com.roms.backend.food.service;

import com.roms.backend.common.config.AppProperties;
import com.roms.backend.common.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;

/** Upload ảnh bằng Cloudinary Upload API (signed upload). */
@Slf4j
@Component
public class CloudinaryClient {

    private static final String FOLDER = "roms/foods";

    private final AppProperties.Cloudinary config;
    private final RestClient restClient;

    public CloudinaryClient(AppProperties properties) {
        this.config = properties.cloudinary();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.restClient = RestClient.builder()
                .baseUrl("https://api.cloudinary.com/v1_1")
                .requestFactory(factory)
                .build();
    }

    public String upload(Resource file) {
        if (!config.isConfigured()) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Chưa cấu hình Cloudinary, hãy dùng link ảnh thay thế");
        }
        long timestamp = Instant.now().getEpochSecond();
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("file", file);
        form.add("api_key", config.apiKey());
        form.add("timestamp", String.valueOf(timestamp));
        form.add("folder", FOLDER);
        form.add("signature", sha1("folder=" + FOLDER + "&timestamp=" + timestamp + config.apiSecret()));
        try {
            Map<?, ?> response = restClient.post()
                    .uri("/{cloud}/image/upload", config.cloudName())
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
            if (response != null && response.get("secure_url") instanceof String url) {
                return url;
            }
            log.error("Cloudinary response has no secure_url");
        } catch (RestClientException ex) {
            log.error("Cloudinary upload failed", ex);
        }
        throw new BusinessException(HttpStatus.BAD_GATEWAY, "Tải ảnh lên thất bại, vui lòng thử lại");
    }

    private String sha1(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-1").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
