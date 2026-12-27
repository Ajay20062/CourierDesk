package com.courierdesk.shipment;

import com.courierdesk.common.InternalHttp;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Registers bookings with Tracking and retries while it is down. */
@Component
public class TrackingRegistrar {
    private static final Logger log = LoggerFactory.getLogger(TrackingRegistrar.class);
    private final ShipmentRepository shipments;
    private final RestClient tracking;

    public TrackingRegistrar(ShipmentRepository shipments, InternalHttp http, @Value("${app.tracking-url}") String url) {
        this.shipments = shipments;
        this.tracking = http.client(url);
    }

    @Scheduled(fixedDelay = 3000)
    void register() {
        for (var s : shipments.findUnregistered()) {
            try {
                tracking.post().uri("/internal/shipments").body(Map.of(
                        "shipmentId", s.getId(), "trackingNo", s.getTrackingNo(),
                        "courierCode", s.getCourierCode(), "receiverEmail", s.getReceiverEmail()))
                        .retrieve().toBodilessEntity();
                shipments.markRegistered(s.getId());
            } catch (RestClientException e) {
                log.warn("Tracking service not reachable; will retry");
                return;
            }
        }
    }
}
