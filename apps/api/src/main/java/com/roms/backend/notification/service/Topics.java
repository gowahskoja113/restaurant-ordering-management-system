package com.roms.backend.notification.service;

public final class Topics {

    public static final String KITCHEN = "/topic/kitchen";
    /** Waiter và admin. */
    public static final String WAITER = "/topic/waiter";
    /** Khách của một lượt: /topic/sessions/{guestToken}. */
    public static final String SESSION_PREFIX = "/topic/sessions/";

    private Topics() {
    }
}
