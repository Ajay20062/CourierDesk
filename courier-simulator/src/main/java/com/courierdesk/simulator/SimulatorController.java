package com.courierdesk.simulator;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Fake Alpha, Bravo and Charlie APIs. State is in memory and is lost on restart. */
@RestController
@RequestMapping("/{courier}")
public class SimulatorController {
    private static final String[] PATH = {"BOOKED", "PICKED_UP", "IN_TRANSIT", "OUT_FOR_DELIVERY", "DELIVERED"};
    private static final String[] CITIES = {"Origin hub", "Origin hub", "Transit hub", "Destination city", "Destination city"};

    private final Environment env;
    private final Map<String, String> byReference = new ConcurrentHashMap<>();
    private final Map<String, Instant> bookedAt = new ConcurrentHashMap<>();
    private final Map<String, Instant> cancelledAt = new ConcurrentHashMap<>();

    public SimulatorController(Environment env) { this.env = env; }

    @PostMapping("/rates")
    Map<String, Object> rate(@PathVariable String courier, @RequestBody Map<String, Object> body, HttpServletRequest req) {
        behave(courier, "rate-delay-ms", req);
        Object weight = body.getOrDefault("weightGrams", body.getOrDefault("weight_g", body.get("grams")));
        long halfKilos = Math.max(1, (((Number) weight).longValue() + 499) / 500);
        return switch (courier) {
            case "alpha" -> Map.of("pricePaise", 3000 + 1800 * halfKilos, "days", 4);
            case "bravo" -> Map.of("amount_in_paise", 4500 + 1700 * halfKilos, "eta_days", 3);
            default -> Map.of("cost", 2500 + 2200 * halfKilos, "tat", 2);
        };
    }

    @PostMapping("/bookings")
    Map<String, String> book(@PathVariable String courier, @RequestBody Map<String, String> body, HttpServletRequest req) {
        behave(courier, "booking-delay-ms", req);
        String reference = body.values().iterator().next();
        String tracking = byReference.computeIfAbsent(courier + ":" + reference, k -> {
            String no = courier.substring(0, 2).toUpperCase() + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
            bookedAt.put(no, Instant.now());
            return no;
        });
        String field = switch (courier) { case "alpha" -> "trackingNo"; case "bravo" -> "awb"; default -> "consignment"; };
        return Map.of(field, tracking);
    }

    @PostMapping("/bookings/{no}/cancel")
    Map<String, String> cancel(@PathVariable String courier, @PathVariable String no, HttpServletRequest req) {
        behave(courier, "booking-delay-ms", req);
        Instant booked = find(no);
        if (!cancelledAt.containsKey(no) && step(booked, Instant.now()) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already picked up");
        }
        cancelledAt.putIfAbsent(no, Instant.now());
        return Map.of("status", "CANCELLED");
    }

    @GetMapping("/track/{no}")
    Map<String, Object> track(@PathVariable String courier, @PathVariable String no, HttpServletRequest req) {
        behave(courier, "booking-delay-ms", req);
        Instant booked = find(no);
        Instant cancelled = cancelledAt.get(no);
        List<Map<String, String>> events = new ArrayList<>();
        int last = cancelled != null ? 0 : step(booked, Instant.now());
        for (int i = 0; i <= last; i++) {
            events.add(event(PATH[i], CITIES[i], booked.plusSeconds(i * stepSeconds())));
        }
        if (cancelled != null) events.add(event("CANCELLED", CITIES[0], cancelled));
        return Map.of("events", events);
    }

    private static Map<String, String> event(String status, String city, Instant time) {
        return Map.of("status", status, "city", city, "time", time.toString());
    }

    private long stepSeconds() { return env.getProperty("sim.status-step-seconds", Long.class, 120L); }

    private int step(Instant booked, Instant now) {
        return (int) Math.min(PATH.length - 1, (now.getEpochSecond() - booked.getEpochSecond()) / stepSeconds());
    }

    private Instant find(String no) {
        Instant at = bookedAt.get(no);
        if (at == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown tracking number");
        return at;
    }

    private void behave(String courier, String delayKey, HttpServletRequest req) {
        if (!env.getRequiredProperty("sim.api-key").equals(req.getHeader("X-Api-Key"))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Bad API key");
        }
        Double failure = env.getProperty("sim." + courier + ".failure-rate", Double.class);
        if (failure == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown courier");
        if (ThreadLocalRandom.current().nextDouble() < failure) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Simulated failure");
        }
        try {
            Thread.sleep(env.getProperty("sim." + courier + "." + delayKey, Long.class, 0L));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
