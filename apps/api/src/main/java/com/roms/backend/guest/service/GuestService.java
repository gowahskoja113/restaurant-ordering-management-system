package com.roms.backend.guest.service;

import com.roms.backend.guest.dto.GuestSessionResponse;
import com.roms.backend.guest.dto.GuestTableResponse;
import com.roms.backend.order.dto.OrderResponse;
import com.roms.backend.order.entity.OrderStatus;
import com.roms.backend.order.service.OrderService;
import com.roms.backend.payment.service.PaymentService;
import com.roms.backend.servicerequest.service.ServiceRequestService;
import com.roms.backend.table.entity.DiningTable;
import com.roms.backend.table.entity.TableSession;
import com.roms.backend.table.service.TableSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/** Ghép dữ liệu của các feature thành màn hình của khách. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GuestService {

    private final TableSessionService sessionService;
    private final OrderService orderService;
    private final ServiceRequestService requestService;
    private final PaymentService paymentService;

    public GuestTableResponse getTable(String qrToken) {
        DiningTable table = sessionService.getTableByQrToken(qrToken);
        return new GuestTableResponse(table.getTableNumber(), table.getCapacity(),
                sessionService.hasActiveSession(table.getId()));
    }

    @Transactional
    public GuestSessionResponse openSession(String qrToken) {
        return toResponse(sessionService.openByQrToken(qrToken));
    }

    public GuestSessionResponse getSession(String sessionToken) {
        return toResponse(sessionService.getByGuestToken(sessionToken));
    }

    private GuestSessionResponse toResponse(TableSession session) {
        List<OrderResponse> orders = orderService.getBySession(session.getId());
        BigDecimal total = orders.stream()
                .filter(order -> order.status() != OrderStatus.CANCELLED)
                .map(OrderResponse::totalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new GuestSessionResponse(session.getGuestToken(), session.getTable().getTableNumber(),
                session.getStatus(), session.getStartedAt(), orders, total,
                requestService.getPendingTypes(session.getId()), paymentService.isOnlinePaymentEnabled(),
                paymentService.getPending(session).orElse(null));
    }
}
