package com.courierdesk.courier;

import java.time.Duration;
import java.util.List;

/** One adapter per courier. Comparison code only sees this interface. */
public interface CourierClient {
    String code();
    Rate rate(Parcel parcel, Duration timeout);
    /** Idempotent on shipmentId: a retry returns the original booking. */
    String book(String shipmentId, Parcel parcel);
    void cancel(String trackingNo);
    List<TrackEvent> track(String trackingNo);

    record Parcel(String fromPin, String toPin, int chargeableGrams) {}
    record Rate(long pricePaise, int deliveryDays) {}
    record TrackEvent(String status, String city, String time) {}
}
