package com.courierdesk.courier;

import java.time.Duration;
import java.util.Map;

public class CharlieClient extends HttpCourierClient {
    public CharlieClient(String baseUrl, String apiKey) { super(baseUrl + "/charlie", apiKey); }

    @Override public String code() { return "CHARLIE"; }

    @Override
    public Rate rate(Parcel p, Duration timeout) {
        var r = post("/rates", Map.of("pickup", p.fromPin(), "drop", p.toPin(),
                "grams", p.chargeableGrams()), timeout);
        return new Rate(r.path("cost").asLong(), r.path("tat").asInt());
    }

    @Override
    public String book(String shipmentId, Parcel p) {
        return post("/bookings", Map.of("orderId", shipmentId), callTimeout()).path("consignment").asString();
    }
}
