package com.roms.backend.notification.service;

import com.roms.backend.auth.security.StaffPrincipal;
import com.roms.backend.notification.dto.NotificationMessage;
import com.roms.backend.notification.entity.EventType;
import com.roms.backend.notification.entity.Notification;
import com.roms.backend.notification.repository.NotificationRepository;
import com.roms.backend.order.entity.Order;
import com.roms.backend.table.entity.TableSession;
import com.roms.backend.user.entity.RoleName;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final int RECENT_LIMIT = 30;

    private final NotificationRepository notificationRepository;
    private final ApplicationEventPublisher eventPublisher;

    /** Lưu thông báo trong transaction hiện tại; WebSocket chỉ được gửi sau khi transaction commit. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(EventType type, String message, TableSession session, Order order) {
        String tableNumber = session.getTable().getTableNumber();
        if (type.isStored()) {
            notificationRepository.save(Notification.builder()
                    .type(type)
                    .message(message)
                    .forKitchen(type.isStoredForKitchen())
                    .forWaiter(type.isStoredForWaiter())
                    .tableNumber(tableNumber)
                    .session(session)
                    .order(order)
                    .build());
        }
        eventPublisher.publishEvent(new RealtimeEvent(
                new NotificationMessage(type, message, tableNumber, order == null ? null : order.getId(),
                        Instant.now()),
                session.getGuestToken()));
    }

    @Transactional(readOnly = true)
    public List<NotificationMessage> getRecent(StaffPrincipal principal) {
        boolean kitchen = principal.hasAnyRole(RoleName.KITCHEN);
        boolean waiter = principal.hasAnyRole(RoleName.WAITER, RoleName.ADMIN);
        return notificationRepository.findRecent(kitchen, waiter, Limit.of(RECENT_LIMIT)).stream()
                .map(NotificationMessage::from).toList();
    }
}
