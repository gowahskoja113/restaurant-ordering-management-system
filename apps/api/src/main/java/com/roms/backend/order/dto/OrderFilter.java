package com.roms.backend.order.dto;

import com.roms.backend.order.entity.OrderStatus;

import java.time.LocalDate;
import java.util.List;

/**
 * @param code   mã order (số trên phiếu)
 * @param from   từ ngày, tính theo múi giờ của quán
 * @param to     đến hết ngày
 * @param active true thì chỉ lấy order của lượt khách đang ngồi
 */
public record OrderFilter(
        List<OrderStatus> status,
        Long tableId,
        Long code,
        LocalDate from,
        LocalDate to,
        Boolean active
) {
}
