package com.roms.backend.payment;

import com.roms.backend.payment.entity.Payment;
import com.roms.backend.payment.entity.PaymentMethod;
import com.roms.backend.payment.entity.PaymentStatus;
import com.roms.backend.payment.repository.PaymentRepository;
import com.roms.backend.support.IntegrationTest;
import com.roms.backend.table.entity.TableSession;
import com.roms.backend.table.repository.TableSessionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;

/** Webhook là endpoint công khai có thể đóng bill, nên phải chắc chắn chỉ PayOS mới dùng được. */
class PayOsWebhookIT extends IntegrationTest {

    private static final String URL = "/api/payments/payos/webhook";

    @Autowired
    private PaymentRepository paymentRepository;
    @Autowired
    private TableSessionRepository sessionRepository;

    @Test
    void forgedWebhookIsRejected() throws Exception {
        TestTable table = newTable();
        long code = pendingPayment(table);
        assertThat(post(URL, null, webhook(code, 50_000, "sai-khoa")).status()).isEqualTo(400);
        assertThat(tableStatus(table)).isEqualTo("PAYMENT_REQUESTED");
    }

    @Test
    void underpaidWebhookDoesNotCloseBill() throws Exception {
        TestTable table = newTable();
        long code = pendingPayment(table);
        assertThat(post(URL, null, webhook(code, 1_000, "test-checksum-key")).status()).isEqualTo(200);
        assertThat(paymentRepository.findByProviderOrderCode(code).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void validWebhookSettlesOnceEvenIfRepeated() throws Exception {
        TestTable table = newTable();
        long code = pendingPayment(table);
        String body = webhook(code, 50_000, "test-checksum-key");
        assertThat(post(URL, null, body).status()).isEqualTo(200);
        assertThat(post(URL, null, body).status()).isEqualTo(200);
        assertThat(paymentRepository.findByProviderOrderCode(code).orElseThrow().getStatus())
                .isEqualTo(PaymentStatus.PAID);
        assertThat(tableStatus(table)).isEqualTo("AVAILABLE");
    }

    @Test
    void registrationPingWithUnknownOrderIsAccepted() throws Exception {
        assertThat(post(URL, null, webhook(123, 3_000, "test-checksum-key")).status()).isEqualTo(200);
    }

    /** Tạo thẳng trong DB để không gọi ra PayOS. */
    private long pendingPayment(TestTable table) {
        String token = openSession(table);
        long order = guestOrder(token, newFood("Món trả online", 50_000), 1).id(".id");
        serve(order);
        TableSession session = sessionRepository.findByGuestToken(token).orElseThrow();
        session.setPaymentInProgress(true);
        sessionRepository.save(session);
        long code = System.nanoTime();
        paymentRepository.save(Payment.builder().session(session).amount(BigDecimal.valueOf(50_000))
                .method(PaymentMethod.PAYOS).providerOrderCode(code).build());
        // Để hệ thống tính lại trạng thái bàn
        post("/api/guest/service-requests", null,
                "{\"sessionToken\":\"%s\",\"type\":\"REQUEST_PAYMENT\"}".formatted(token));
        return code;
    }

    private static String webhook(long orderCode, long amount, String key) throws Exception {
        String content = "amount=" + amount + "&code=00&counterAccountName=&description=ROMS&orderCode=" + orderCode;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = HexFormat.of().formatHex(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        return """
                {"code":"00","success":true,"signature":"%s","data":{"orderCode":%d,"amount":%d,
                 "description":"ROMS","code":"00","counterAccountName":null}}
                """.formatted(signature, orderCode, amount);
    }
}
