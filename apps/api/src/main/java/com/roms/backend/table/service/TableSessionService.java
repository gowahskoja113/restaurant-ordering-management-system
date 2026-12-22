package com.roms.backend.table.service;

import com.roms.backend.common.exception.BusinessException;
import com.roms.backend.common.exception.ResourceNotFoundException;
import com.roms.backend.notification.entity.EventType;
import com.roms.backend.notification.service.NotificationService;
import com.roms.backend.order.entity.OrderStatus;
import com.roms.backend.order.repository.OrderRepository;
import com.roms.backend.servicerequest.entity.RequestStatus;
import com.roms.backend.servicerequest.entity.RequestType;
import com.roms.backend.servicerequest.repository.ServiceRequestRepository;
import com.roms.backend.table.entity.DiningTable;
import com.roms.backend.table.entity.SessionStatus;
import com.roms.backend.table.entity.TableSession;
import com.roms.backend.table.entity.TableStatus;
import com.roms.backend.table.repository.DiningTableRepository;
import com.roms.backend.table.repository.TableSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Quản lý lượt khách tại bàn.
 *
 * <p>Mọi thao tác ghi liên quan đến một bàn (order, yêu cầu, thanh toán) đều phải khóa dòng của bàn đó trước
 * bằng {@link #lockTable}, để không xảy ra race như "vừa thanh toán xong vừa có order mới".
 */
@Service
@RequiredArgsConstructor
@Transactional
public class TableSessionService {

    private final DiningTableRepository tableRepository;
    private final TableSessionRepository sessionRepository;
    private final OrderRepository orderRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final NotificationService notificationService;

    @Transactional(propagation = Propagation.MANDATORY)
    public DiningTable lockTable(Long tableId) {
        return tableRepository.findByIdForUpdate(tableId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bàn"));
    }

    /** Khóa bàn rồi mới đọc session, để trạng thái session đọc được là mới nhất. */
    @Transactional(propagation = Propagation.MANDATORY)
    public TableSession lockByGuestToken(String guestToken) {
        Long tableId = sessionRepository.findTableIdByGuestToken(guestToken)
                .orElseThrow(TableSessionService::sessionNotFound);
        lockTable(tableId);
        return getByGuestToken(guestToken);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public TableSession lockActiveByGuestToken(String guestToken) {
        TableSession session = lockByGuestToken(guestToken);
        requireActive(session);
        return session;
    }

    @Transactional(readOnly = true)
    public TableSession getByGuestToken(String guestToken) {
        return sessionRepository.findByGuestToken(guestToken).orElseThrow(TableSessionService::sessionNotFound);
    }

    @Transactional(readOnly = true)
    public TableSession getActiveByTableId(Long tableId) {
        return sessionRepository.findByTableIdAndStatus(tableId, SessionStatus.ACTIVE)
                .orElseThrow(() -> BusinessException.conflict("Bàn chưa có khách"));
    }

    @Transactional(readOnly = true)
    public DiningTable getTableByQrToken(String qrToken) {
        return tableRepository.findByQrTokenAndDeletedFalse(qrToken)
                .orElseThrow(() -> new ResourceNotFoundException("Mã QR không hợp lệ"));
    }

    @Transactional(readOnly = true)
    public boolean hasActiveSession(Long tableId) {
        return sessionRepository.findByTableIdAndStatus(tableId, SessionStatus.ACTIVE).isPresent();
    }

    public TableSession openByQrToken(String qrToken) {
        Long tableId = tableRepository.findIdByQrToken(qrToken)
                .orElseThrow(() -> new ResourceNotFoundException("Mã QR không hợp lệ"));
        return getOrCreateActiveSession(tableId);
    }

    public TableSession getOrCreateActiveSession(Long tableId) {
        DiningTable table = lockTable(tableId);
        if (table.isDeleted()) {
            throw new ResourceNotFoundException("Không tìm thấy bàn");
        }
        return sessionRepository.findByTableIdAndStatus(tableId, SessionStatus.ACTIVE).orElseGet(() -> {
            TableSession session = sessionRepository.save(TableSession.builder()
                    .table(table)
                    .guestToken(UUID.randomUUID().toString())
                    .startedAt(Instant.now())
                    .build());
            table.setStatus(TableStatus.OCCUPIED);
            notificationService.publish(EventType.TABLE_UPDATED, "Bàn " + table.getTableNumber() + " có khách",
                    session, null);
            return session;
        });
    }

    /** Waiter đóng lượt khi khách rời đi mà không có gì để thanh toán. */
    public void closeWithoutPayment(Long tableId) {
        lockTable(tableId);
        TableSession session = getActiveByTableId(tableId);
        if (orderRepository.existsBySessionIdAndStatusNot(session.getId(), OrderStatus.CANCELLED)) {
            throw BusinessException.conflict("Bàn còn order chưa thanh toán");
        }
        close(session);
        notificationService.publish(EventType.TABLE_UPDATED,
                "Bàn " + session.getTable().getTableNumber() + " đã trống", session, null);
    }

    /** Đóng lượt và trả bàn về trống. Người gọi phải đang giữ khóa của bàn. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void close(TableSession session) {
        Instant now = Instant.now();
        serviceRequestRepository.findBySessionIdAndStatus(session.getId(), RequestStatus.PENDING).forEach(request -> {
            request.setStatus(RequestStatus.COMPLETED);
            request.setHandledAt(now);
        });
        session.close();
        session.getTable().setStatus(TableStatus.AVAILABLE);
    }

    /** Tính lại trạng thái bàn sau khi order, yêu cầu hoặc thanh toán thay đổi. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void refreshTableStatus(TableSession session) {
        session.getTable().setStatus(resolveStatus(session));
    }

    private TableStatus resolveStatus(TableSession session) {
        if (!session.isActive()) {
            return TableStatus.AVAILABLE;
        }
        if (session.isPaymentInProgress() || serviceRequestRepository.existsBySessionIdAndTypeAndStatus(
                session.getId(), RequestType.REQUEST_PAYMENT, RequestStatus.PENDING)) {
            return TableStatus.PAYMENT_REQUESTED;
        }
        Set<OrderStatus> statuses = orderRepository.findStatusesBySessionId(session.getId());
        if (orderRepository.existsReadyItem(session.getId())) {
            return TableStatus.FOOD_READY;
        }
        if (statuses.contains(OrderStatus.PREPARING) || statuses.contains(OrderStatus.CONFIRMED)) {
            return TableStatus.FOOD_PREPARING;
        }
        return statuses.contains(OrderStatus.PENDING) ? TableStatus.ORDERING : TableStatus.OCCUPIED;
    }

    public static void requireActive(TableSession session) {
        if (!session.isActive()) {
            throw BusinessException.conflict("Lượt phục vụ này đã kết thúc, vui lòng quét lại mã QR");
        }
    }

    private static ResourceNotFoundException sessionNotFound() {
        return new ResourceNotFoundException("Không tìm thấy lượt phục vụ, vui lòng quét lại mã QR");
    }
}
