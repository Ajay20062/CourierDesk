package com.courierdesk.courier;

import java.time.Duration;
import java.util.Map;

/** Bravo uses different field names and weight in grams. */
public class BravoClient extends HttpCourierClient {
    public BravoClient(String baseUrl, String apiKey) { super(baseUrl + "/bravo", apiKey); }

    @Override public String code() { return "BRAVO"; }

    @Override
    public Rate rate(Parcel p, Duration timeout) {
        var r = post("/rates", Map.of("origin", p.fromPin(), "destination", p.toPin(),
                "weight_g", p.chargeableGrams()), timeout);
        return new Rate(r.path("amount_in_paise").asLong(), r.path("eta_days").asInt());
    }

    @Override
    public String book(String shipmentId, Parcel p) {
        return post("/bookings", Map.of("client_ref", shipmentId), callTimeout()).path("awb").asString();
    }
}
