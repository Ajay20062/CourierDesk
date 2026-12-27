package com.courierdesk.tracking;

import com.courierdesk.common.ShipmentStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tracked_shipments")
public class Tracked {
    @Id @Column(name = "shipment_id") private UUID shipmentId;
    @Column(name = "tracking_no") private String trackingNo;
    @Column(name = "courier_code") private String courierCode;
    @Column(name = "receiver_email") private String receiverEmail;
    @Enumerated(EnumType.STRING) private ShipmentStatus status;
    @Column(name = "next_check_at") private Instant nextCheckAt;

    protected Tracked() {}

    public Tracked(UUID shipmentId, String trackingNo, String courierCode, String receiverEmail) {
        this.shipmentId = shipmentId;
        this.trackingNo = trackingNo;
        this.courierCode = courierCode;
        this.receiverEmail = receiverEmail;
        this.status = ShipmentStatus.BOOKED;
        this.nextCheckAt = Instant.now();
    }

    public UUID getShipmentId() { return shipmentId; }
    public String getTrackingNo() { return trackingNo; }
    public String getCourierCode() { return courierCode; }
    public String getReceiverEmail() { return receiverEmail; }
    public ShipmentStatus getStatus() { return status; }

    public void moveTo(ShipmentStatus to) { this.status = to; }
    public void checkAgainAt(Instant at) { this.nextCheckAt = status.isFinal() ? null : at; }
}
