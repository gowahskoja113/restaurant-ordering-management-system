package com.roms.backend.notification.service;

import com.roms.backend.notification.dto.NotificationMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
class RealtimeEventListener {

    private final SimpMessagingTemplate messagingTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onEvent(RealtimeEvent event) {
        if (event.message().type().isSentToKitchen()) {
            send(Topics.KITCHEN, event.message());
        }
        send(Topics.WAITER, event.message());
        send(Topics.SESSION_PREFIX + event.guestToken(), event.message());
    }

    /** Dữ liệu đã commit, nên lỗi gửi real-time không được làm request thất bại. */
    private void send(String destination, NotificationMessage message) {
        try {
            messagingTemplate.convertAndSend(destination, message);
        } catch (MessagingException ex) {
            log.warn("Cannot send {} to WebSocket", message.type(), ex);
        }
    }
}
