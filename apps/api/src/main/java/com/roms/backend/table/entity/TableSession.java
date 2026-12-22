package com.roms.backend.table.entity;

import com.roms.backend.common.entity.BaseEntity;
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

import java.time.Instant;

/** Một lượt khách ngồi tại bàn. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "table_sessions")
public class TableSession extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "table_id", nullable = false)
    private DiningTable table;

    /**
     * Khóa truy cập của khách trong lượt này. Khác với qrToken (cố định theo bàn), nên khách cũ
     * không xem hay đặt món được vào lượt của khách sau.
     */
    @Column(name = "guest_token", nullable = false, unique = true, length = 36)
    private String guestToken;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private SessionStatus status = SessionStatus.ACTIVE;

    /** Đang có payment PENDING: không nhận thêm order để số tiền không bị lệch. */
    @Column(name = "payment_in_progress", nullable = false)
    private boolean paymentInProgress;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    public boolean isActive() {
        return status == SessionStatus.ACTIVE;
    }

    public void close() {
        status = SessionStatus.CLOSED;
        paymentInProgress = false;
        endedAt = Instant.now();
    }
}
