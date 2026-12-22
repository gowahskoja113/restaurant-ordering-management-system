package com.roms.backend.report.dto;

import java.math.BigDecimal;

/**
 * @param revenue      tổng tiền đã thu trong kỳ
 * @param paymentCount số lượt khách đã thanh toán
 * @param orderCount   số order được tạo trong kỳ, gồm cả order đã hủy
 */
public record SummaryResponse(BigDecimal revenue, long paymentCount, long orderCount, long cancelledOrderCount) {
}
