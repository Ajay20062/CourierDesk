package com.courierdesk.rate;

/** FR-8: volumetric = L*W*H/5000 kg; charge the higher weight, rounded up to 0.5 kg. */
public final class Weight {
    private Weight() {}

    public static int chargeableGrams(double weightKg, double lengthCm, double widthCm, double heightCm) {
        double actual = weightKg * 1000;
        double volumetric = lengthCm * widthCm * heightCm / 5.0; // grams
        long grams = Math.round(Math.max(actual, volumetric));
        return (int) (Math.max(1, (grams + 499) / 500) * 500);
    }
}
