package com.roms.backend.notification.dto;

import com.roms.backend.notification.entity.EventType;
import com.roms.backend.notification.entity.Notification;

import java.time.Instant;

/** Không được chứa guestToken: message này gửi chung cho mọi nhân viên. */
public record NotificationMessage(
        EventType type,
        String message,
        String tableNumber,
        Long orderId,
        Instant createdAt
) {

    public static NotificationMessage from(Notification notification) {
        return new NotificationMessage(notification.getType(), notification.getMessage(),
                notification.getTableNumber(),
                notification.getOrder() == null ? null : notification.getOrder().getId(),
                notification.getCreatedAt());
    }
}
