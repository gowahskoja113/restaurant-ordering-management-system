package com.roms.backend.payment.entity;

import com.roms.backend.common.entity.BaseEntity;
import com.roms.backend.table.entity.TableSession;
import com.roms.backend.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** Thanh toán cho cả lượt khách (gồm mọi order chưa hủy). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "payments")
public class Payment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private TableSession session;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.PENDING;

    /** orderCode phía PayOS, chỉ có khi method = PAYOS. */
    @Column(name = "provider_order_code")
    private Long providerOrderCode;

    @Column(name = "checkout_url", length = 500)
    private String checkoutUrl;

    /** Nội dung VietQR để frontend tự vẽ mã. */
    @Column(name = "qr_code", length = 1000)
    private String qrCode;

    @Column(name = "paid_at")
    private Instant paidAt;

    /** Nhân viên thu tiền mặt; null nếu cổng thanh toán xác nhận. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "confirmed_by")
    private User confirmedBy;
}
