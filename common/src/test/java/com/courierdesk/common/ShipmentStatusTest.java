package com.courierdesk.common;

import static com.courierdesk.common.ShipmentStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ShipmentStatusTest {
    @Test
    void onlyListedChangesAreAccepted() {
        assertThat(BOOKED.canMoveTo(CANCELLED)).isTrue();
        assertThat(PICKED_UP.canMoveTo(CANCELLED)).isFalse();
        assertThat(DELIVERY_FAILED.canMoveTo(OUT_FOR_DELIVERY)).isTrue();
        assertThat(BOOKED.canMoveTo(DELIVERED)).isFalse();
        assertThat(DELIVERED.isFinal()).isTrue();
    }
}
