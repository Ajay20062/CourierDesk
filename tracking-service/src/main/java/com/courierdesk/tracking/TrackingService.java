package com.courierdesk.tracking;

import com.courierdesk.common.InternalHttp;
import com.courierdesk.common.ShipmentStatus;
import com.courierdesk.courier.CourierClient.TrackEvent;
import com.courierdesk.courier.CourierRegistry;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class TrackingService {
    private static final Logger log = LoggerFactory.getLogger(TrackingService.class);

    private final TrackedRepository tracked;
    private final EventRepository events;
    private final CourierRegistry couriers;
    private final JavaMailSender mail;
    private final ThreadPoolTaskExecutor trackingExecutor;
    private final TransactionTemplate tx;
    private final RestClient shipment;
    private final long intervalSeconds;

    public TrackingService(TrackedRepository tracked, EventRepository events, CourierRegistry couriers,
                           JavaMailSender mail, ThreadPoolTaskExecutor trackingExecutor, TransactionTemplate tx,
                           InternalHttp http, @Value("${app.shipment-url}") String shipmentUrl,
                           @Value("${app.check-interval-seconds}") long intervalSeconds) {
        this.tracked = tracked;
        this.events = events;
        this.couriers = couriers;
        this.mail = mail;
        this.trackingExecutor = trackingExecutor;
        this.tx = tx;
        this.shipment = http.client(shipmentUrl);
        this.intervalSeconds = intervalSeconds;
    }

    /** TH-3: fixedDelay never starts a new run while the last one is running; join() keeps that true. */
    @Scheduled(fixedDelay = 5000)
    void run() {
        var due = tracked.findTop500ByNextCheckAtBeforeOrderByNextCheckAt(Instant.now());
        CompletableFuture.allOf(due.stream()
                .map(t -> CompletableFuture.runAsync(() -> check(t), trackingExecutor))
                .toArray(CompletableFuture[]::new)).join();
        sync();
    }

    private void check(Tracked t) {
        log.info("Checking shipment {}", t.getShipmentId());
        try {
            apply(t, couriers.get(t.getCourierCode()).track(t.getTrackingNo()));
        } catch (RuntimeException e) {
            log.warn("Check failed for {}: {}", t.getShipmentId(), e.getClass().getSimpleName());
        }
        t.checkAgainAt(Instant.now().plusSeconds(intervalSeconds));
        tracked.save(t);
    }

    /** The courier sends the whole history, so no step is skipped if a check was missed. */
    private void apply(Tracked t, List<TrackEvent> history) {
        for (var e : history) {
            ShipmentStatus to;
            try {
                to = ShipmentStatus.valueOf(e.status());
            } catch (IllegalArgumentException ex) {
                log.warn("Unknown status for {}", t.getShipmentId());
                continue;
            }
            var time = Instant.parse(e.time());
            boolean first = to == ShipmentStatus.BOOKED && events.findByShipmentIdOrderByEventTime(t.getShipmentId()).isEmpty();
            if (!first && !t.getStatus().canMoveTo(to)) continue; // FR-22; repeats of old steps land here
            tx.executeWithoutResult(s -> {
                if (!first) t.moveTo(to);
                tracked.save(t);
                events.save(new TrackingEvent(t.getShipmentId(), to, e.city(), time));
            });
            if (to == ShipmentStatus.OUT_FOR_DELIVERY || to == ShipmentStatus.DELIVERED) email(t, to);
        }
    }

    /** FR-23: a mail failure never blocks the status update. */
    private void email(Tracked t, ShipmentStatus status) {
        try {
            var message = new SimpleMailMessage();
            message.setFrom("no-reply@courierdesk.local");
            message.setTo(t.getReceiverEmail());
            message.setSubject("Parcel " + t.getTrackingNo() + ": " + status.name().replace('_', ' ').toLowerCase());
            message.setText("Your parcel " + t.getTrackingNo() + " is now " + status.name().replace('_', ' ').toLowerCase() + ".");
            mail.send(message);
        } catch (RuntimeException e) {
            log.warn("Email failed for shipment {}", t.getShipmentId());
        }
    }

    /** Sends saved changes to the Shipment service in order; stops and retries later if it is down. */
    private void sync() {
        for (var event : events.findTop200BySyncedFalseOrderByEventTime()) {
            try {
                if (event.getStatus() != ShipmentStatus.BOOKED) {
                    shipment.post().uri("/internal/shipments/{id}/status", event.getShipmentId())
                            .body(Map.of("status", event.getStatus())).retrieve().toBodilessEntity();
                }
                event.markSynced();
                events.save(event);
            } catch (RestClientException e) {
                log.warn("Shipment service not reachable; will retry");
                return;
            }
        }
    }
}
