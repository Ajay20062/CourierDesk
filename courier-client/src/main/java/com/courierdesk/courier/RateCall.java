package com.courierdesk.courier;

import java.time.Duration;

/** One retry for a failed rate call, inside a single time budget. A 4xx is never retried. */
public final class RateCall {
    private RateCall() {}

    public static CourierClient.Rate withRetry(CourierClient client, CourierClient.Parcel parcel, Duration budget) {
        long deadline = System.nanoTime() + budget.toNanos();
        try {
            return client.rate(parcel, budget);
        } catch (CourierException e) {
            Duration left = Duration.ofNanos(deadline - System.nanoTime());
            if (e.rejected() || left.toMillis() <= 0) throw e;
            return client.rate(parcel, left);
        }
    }
}
