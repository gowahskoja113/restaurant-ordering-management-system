package com.roms.backend.payment.dto;

import com.roms.backend.order.dto.OrderResponse;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * @param orders         các order chưa hủy của lượt hiện tại
 * @param payable        true khi mọi món đã được phục vụ
 * @param pendingPayment thanh toán đang chờ, null nếu chưa có
 */
public record BillResponse(
        Long tableId,
        String tableNumber,
        Instant startedAt,
        List<OrderResponse> orders,
        BigDecimal totalAmount,
        boolean payable,
        boolean onlinePaymentEnabled,
        PaymentResponse pendingPayment
) {
}
