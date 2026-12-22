package com.roms.backend.servicerequest.dto;

import com.roms.backend.servicerequest.entity.RequestStatus;
import com.roms.backend.servicerequest.entity.RequestType;
import com.roms.backend.servicerequest.entity.ServiceRequest;
import com.roms.backend.table.entity.DiningTable;

import java.time.Instant;

public record ServiceRequestResponse(
        Long id,
        Long tableId,
        String tableNumber,
        RequestType type,
        RequestStatus status,
        String handledByName,
        Instant handledAt,
        Instant createdAt
) {

    public static ServiceRequestResponse from(ServiceRequest request) {
        DiningTable table = request.getSession().getTable();
        return new ServiceRequestResponse(request.getId(), table.getId(), table.getTableNumber(), request.getType(),
                request.getStatus(), request.getHandledBy() == null ? null : request.getHandledBy().getFullName(),
                request.getHandledAt(), request.getCreatedAt());
    }
}
