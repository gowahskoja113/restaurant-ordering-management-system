package com.roms.backend.notification.service;

import com.roms.backend.notification.dto.NotificationMessage;

record RealtimeEvent(NotificationMessage message, String guestToken) {
}
