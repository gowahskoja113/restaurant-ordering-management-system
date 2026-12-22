package com.roms.backend.guest.dto;

public record GuestTableResponse(String tableNumber, int capacity, boolean occupied) {
}
