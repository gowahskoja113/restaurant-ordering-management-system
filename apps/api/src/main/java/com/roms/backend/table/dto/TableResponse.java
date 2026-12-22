package com.roms.backend.table.dto;

import com.roms.backend.table.entity.DiningTable;
import com.roms.backend.table.entity.TableSession;
import com.roms.backend.table.entity.TableStatus;

import java.time.Instant;

/** @param sessionStartedAt null nếu bàn đang trống */
public record TableResponse(
        Long id,
        String tableNumber,
        int capacity,
        TableStatus status,
        String qrUrl,
        Instant sessionStartedAt,
        Instant createdAt,
        Instant updatedAt
) {

    public static TableResponse from(DiningTable table, TableSession activeSession, String frontendUrl) {
        return new TableResponse(table.getId(), table.getTableNumber(), table.getCapacity(), table.getStatus(),
                frontendUrl + "/table/" + table.getQrToken(),
                activeSession == null ? null : activeSession.getStartedAt(),
                table.getCreatedAt(), table.getUpdatedAt());
    }
}
