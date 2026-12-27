package com.courierdesk.common;

import java.util.Set;

/** FR-22: the only status changes that are accepted. */
public enum ShipmentStatus {
    CREATED, BOOKED, BOOKING_FAILED, CANCELLED, PICKED_UP, IN_TRANSIT,
    OUT_FOR_DELIVERY, DELIVERED, DELIVERY_FAILED, RETURNED;

    public Set<ShipmentStatus> next() {
        return switch (this) {
            case CREATED -> Set.of(BOOKED, BOOKING_FAILED);
            case BOOKED -> Set.of(PICKED_UP, CANCELLED);
            case PICKED_UP -> Set.of(IN_TRANSIT);
            case IN_TRANSIT -> Set.of(OUT_FOR_DELIVERY);
            case OUT_FOR_DELIVERY -> Set.of(DELIVERED, DELIVERY_FAILED);
            case DELIVERY_FAILED -> Set.of(OUT_FOR_DELIVERY, RETURNED);
            case BOOKING_FAILED, CANCELLED, DELIVERED, RETURNED -> Set.of();
        };
    }

    public boolean canMoveTo(ShipmentStatus to) { return next().contains(to); }

    public boolean isFinal() { return next().isEmpty(); }
}
