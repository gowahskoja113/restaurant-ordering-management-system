package com.roms.backend.table.entity;

/** Được hệ thống tính lại từ session/order/yêu cầu của bàn, không sửa tay. */
public enum TableStatus {
    AVAILABLE,
    OCCUPIED,
    /** Có order đang chờ bếp nhận. */
    ORDERING,
    FOOD_PREPARING,
    /** Có món đã xong, chờ waiter mang ra. */
    FOOD_READY,
    PAYMENT_REQUESTED
}
