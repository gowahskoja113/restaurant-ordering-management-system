package com.roms.backend.notification.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Sự kiện real-time. Waiter/admin và khách của bàn luôn nhận được để cập nhật màn hình;
 * các cờ cho biết bếp có cần nhận không và có lưu vào danh sách thông báo của ai.
 */
@Getter
@RequiredArgsConstructor
public enum EventType {
    NEW_ORDER(true, true, true),
    ORDER_CONFIRMED(true, false, false),
    ORDER_PREPARING(true, false, false),
    ITEM_READY(true, false, true),
    ORDER_READY(true, false, true),
    ITEM_SERVED(true, false, false),
    ORDER_SERVED(true, false, false),
    ORDER_CANCELLED(true, true, true),
    CALL_WAITER(false, false, true),
    SUPPORT_REQUESTED(false, false, true),
    PAYMENT_REQUESTED(false, false, true),
    REQUEST_COMPLETED(false, false, false),
    PAYMENT_CREATED(false, false, false),
    PAYMENT_CANCELLED(false, false, false),
    PAYMENT_COMPLETED(true, false, true),
    TABLE_UPDATED(false, false, false);

    private final boolean sentToKitchen;
    private final boolean storedForKitchen;
    private final boolean storedForWaiter;

    public boolean isStored() {
        return storedForKitchen || storedForWaiter;
    }
}
