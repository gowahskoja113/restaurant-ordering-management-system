package com.roms.backend.guest.dto;

import com.roms.backend.order.dto.OrderResponse;
import com.roms.backend.payment.dto.PaymentResponse;
import com.roms.backend.servicerequest.entity.RequestType;
import com.roms.backend.table.entity.SessionStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * @param sessionToken    dùng cho mọi API tiếp theo của khách
 * @param totalAmount     tạm tính, không gồm order đã hủy
 * @param pendingRequests yêu cầu đã gửi, nhân viên chưa xử lý
 */
public record GuestSessionResponse(
        String sessionToken,
        String tableNumber,
        SessionStatus status,
        Instant startedAt,
        List<OrderResponse> orders,
        BigDecimal totalAmount,
        List<RequestType> pendingRequests,
        boolean onlinePaymentEnabled,
        PaymentResponse pendingPayment
) {
}
