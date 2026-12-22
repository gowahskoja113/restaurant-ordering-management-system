package com.roms.backend.payment.service;

import com.roms.backend.common.config.AppProperties;
import com.roms.backend.common.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Tài liệu API: https://payos.vn/docs/api/ */
@Slf4j
@Component
public class PayOsClient {

    public record PaymentLink(String checkoutUrl, String qrCode) {
    }

    /** @param status PENDING, PROCESSING, PAID, CANCELLED, EXPIRED... */
    public record PaymentInfo(String status, long amountPaid) {
    }

    private final AppProperties.PayOs config;
    private final RestClient restClient;

    public PayOsClient(AppProperties properties) {
        this.config = properties.payos();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = RestClient.builder()
                .baseUrl("https://api-merchant.payos.vn/v2/payment-requests")
                .requestFactory(factory)
                .defaultHeader("x-client-id", config.clientId())
                .defaultHeader("x-api-key", config.apiKey())
                .build();
    }

    public boolean isConfigured() {
        return config.isConfigured();
    }

    public PaymentLink createLink(long orderCode, long amount, String description) {
        Map<String, Object> signed = Map.of(
                "amount", amount,
                "cancelUrl", config.cancelUrl(),
                "description", description,
                "orderCode", orderCode,
                "returnUrl", config.returnUrl());
        Map<String, Object> body = new TreeMap<>(signed);
        body.put("signature", sign(signed));
        JsonNode data = call(() -> restClient.post().body(body).retrieve().body(JsonNode.class));
        return new PaymentLink(data.path("checkoutUrl").asString(), data.path("qrCode").asString());
    }

    public PaymentInfo getInfo(long orderCode) {
        JsonNode data = call(() -> restClient.get().uri("/{id}", orderCode).retrieve().body(JsonNode.class));
        return new PaymentInfo(data.path("status").asString(), data.path("amountPaid").asLong());
    }

    public void cancel(long orderCode) {
        call(() -> restClient.post().uri("/{id}/cancel", orderCode)
                .body(Map.of("cancellationReason", "Huy tai quan")).retrieve().body(JsonNode.class));
    }

    /** Kiểm tra webhook thực sự do PayOS gửi. */
    public boolean isValidWebhook(JsonNode payload) {
        JsonNode data = payload.path("data");
        String signature = payload.path("signature").asString("");
        if (!config.isConfigured() || !data.isObject() || signature.isEmpty()) {
            return false;
        }
        Map<String, Object> fields = new TreeMap<>();
        data.properties().forEach(entry -> {
            JsonNode value = entry.getValue();
            fields.put(entry.getKey(), value.isNull() ? "" : value.isContainer() ? value.toString() : value.asString());
        });
        return MessageDigest.isEqual(sign(fields).getBytes(StandardCharsets.UTF_8),
                signature.toLowerCase().getBytes(StandardCharsets.UTF_8));
    }

    /** HMAC-SHA256 của "key1=value1&key2=value2..." với key xếp theo alphabet. */
    String sign(Map<String, Object> fields) {
        String content = new TreeMap<>(fields).entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining("&"));
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(config.checksumKey().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /** PayOS trả HTTP 200 cả khi lỗi nghiệp vụ, kết quả thật nằm ở field "code". */
    private JsonNode call(java.util.function.Supplier<JsonNode> request) {
        try {
            JsonNode response = request.get();
            if (response != null && "00".equals(response.path("code").asString(""))) {
                return response.path("data");
            }
            log.error("PayOS error: {}", response == null ? "empty response"
                    : response.path("code").asString("") + " " + response.path("desc").asString(""));
        } catch (RestClientException ex) {
            log.error("PayOS request failed: {}", ex.getMessage());
        }
        throw new BusinessException(HttpStatus.BAD_GATEWAY, "Cổng thanh toán PayOS đang lỗi, vui lòng thử lại");
    }
}
