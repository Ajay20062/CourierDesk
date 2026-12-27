package com.courierdesk.tracking;

import com.courierdesk.common.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
public class TrackingController {
    record Register(@NotNull UUID shipmentId, @NotBlank String trackingNo, @NotBlank String courierCode,
                    @NotBlank String receiverEmail) {}

    private final TrackedRepository tracked;
    private final EventRepository events;

    public TrackingController(TrackedRepository tracked, EventRepository events) {
        this.tracked = tracked;
        this.events = events;
    }

    @PostMapping("/internal/shipments")
    void register(@Valid @RequestBody Register body) {
        if (!tracked.existsById(body.shipmentId())) {
            tracked.save(new Tracked(body.shipmentId(), body.trackingNo(), body.courierCode(), body.receiverEmail()));
        }
    }

    /** FR-24: status, time and city only. */
    @GetMapping("/api/v1/tracking/{trackingNo}")
    Map<String, Object> history(@PathVariable String trackingNo) {
        var t = tracked.findByTrackingNo(trackingNo).orElseThrow(() -> ApiException.notFound("Tracking number"));
        var list = events.findByShipmentIdOrderByEventTime(t.getShipmentId()).stream()
                .map(e -> Map.of("status", e.getStatus().name(), "time", e.getEventTime().toString(), "city", e.getCity()))
                .toList();
        return Map.of("trackingNo", t.getTrackingNo(), "status", t.getStatus().name(), "events", list);
    }
}
