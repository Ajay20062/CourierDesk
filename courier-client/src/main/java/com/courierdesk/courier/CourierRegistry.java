package com.courierdesk.courier;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** To add a fourth courier: write an adapter and add it to standard(). */
public final class CourierRegistry {
    private final Map<String, CourierClient> byCode = new LinkedHashMap<>();

    public CourierRegistry(List<CourierClient> clients) {
        clients.forEach(c -> byCode.put(c.code(), c));
    }

    public static CourierRegistry standard(String url, String apiKey) {
        return new CourierRegistry(List.of(
                new AlphaClient(url, apiKey), new BravoClient(url, apiKey), new CharlieClient(url, apiKey)));
    }

    public CourierClient get(String code) {
        var client = byCode.get(code);
        if (client == null) throw new CourierException("Unknown courier " + code, true);
        return client;
    }

    public List<CourierClient> all() { return List.copyOf(byCode.values()); }
}
