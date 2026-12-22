package com.roms.backend.table.entity;

import com.roms.backend.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dining_tables")
public class DiningTable extends BaseEntity {

    @Column(name = "table_number", nullable = false, length = 20)
    private String tableNumber;

    @Column(nullable = false)
    private int capacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private TableStatus status = TableStatus.AVAILABLE;

    /** Chuỗi ngẫu nhiên nằm trong URL của QR, để không đoán được bàn khác từ id. */
    @Column(name = "qr_token", nullable = false, unique = true, length = 36)
    private String qrToken;

    @Column(nullable = false)
    private boolean deleted;
}
