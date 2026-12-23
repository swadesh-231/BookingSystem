package com.entity.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Set;

@Getter
@RequiredArgsConstructor
public enum Role {
    GUEST(Set.of(
            Permission.PROFILE_READ, Permission.PROFILE_WRITE,
            Permission.GUEST_READ, Permission.GUEST_WRITE,
            Permission.BOOKING_READ, Permission.BOOKING_CREATE, Permission.BOOKING_CANCEL,
            Permission.PAYMENT_CREATE)),
    HOTEL_MANAGER(Set.of(
            Permission.PROFILE_READ, Permission.PROFILE_WRITE,
            Permission.HOTEL_READ, Permission.HOTEL_WRITE,
            Permission.ROOM_READ, Permission.ROOM_WRITE,
            Permission.INVENTORY_READ, Permission.INVENTORY_WRITE,
            Permission.HOTEL_BOOKING_READ, Permission.REPORT_READ));

    private final Set<Permission> permissions;
}
