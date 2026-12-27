package com.courierdesk.rate;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class WeightTest {
    @Test
    void volumetricExampleFromThePrd() {
        assertThat(Weight.chargeableGrams(3, 40, 30, 20)).isEqualTo(5000);
    }

    @Test
    void roundsUpToHalfKilo() {
        assertThat(Weight.chargeableGrams(1.2, 10, 10, 10)).isEqualTo(1500);
        assertThat(Weight.chargeableGrams(0.5, 1, 1, 1)).isEqualTo(500);
        assertThat(Weight.chargeableGrams(0.01, 1, 1, 1)).isEqualTo(500);
    }
}
