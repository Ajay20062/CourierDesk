package com.courierdesk.tracking;

import com.courierdesk.common.ShipmentStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tracking_events")
public class TrackingEvent {
    @Id private UUID id;
    @Column(name = "shipment_id") private UUID shipmentId;
    @Enumerated(EnumType.STRING) private ShipmentStatus status;
    private String city;
    @Column(name = "event_time") private Instant eventTime;
    private boolean synced;

    protected TrackingEvent() {}

    public TrackingEvent(UUID shipmentId, ShipmentStatus status, String city, Instant eventTime) {
        this.id = UUID.randomUUID();
        this.shipmentId = shipmentId;
        this.status = status;
        this.city = city;
        this.eventTime = eventTime;
    }

    public UUID getShipmentId() { return shipmentId; }
    public ShipmentStatus getStatus() { return status; }
    public String getCity() { return city; }
    public Instant getEventTime() { return eventTime; }
    public void markSynced() { this.synced = true; }
}
