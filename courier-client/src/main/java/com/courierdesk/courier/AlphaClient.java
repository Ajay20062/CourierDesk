package com.courierdesk.courier;

import java.time.Duration;
import java.util.Map;

public class AlphaClient extends HttpCourierClient {
    public AlphaClient(String baseUrl, String apiKey) { super(baseUrl + "/alpha", apiKey); }

    @Override public String code() { return "ALPHA"; }

    @Override
    public Rate rate(Parcel p, Duration timeout) {
        var r = post("/rates", Map.of("fromPin", p.fromPin(), "toPin", p.toPin(),
                "weightGrams", p.chargeableGrams()), timeout);
        return new Rate(r.path("pricePaise").asLong(), r.path("days").asInt());
    }

    @Override
    public String book(String shipmentId, Parcel p) {
        return post("/bookings", Map.of("reference", shipmentId), callTimeout()).path("trackingNo").asString();
    }
}
