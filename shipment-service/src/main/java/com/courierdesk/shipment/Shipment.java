package com.courierdesk.shipment;

import com.courierdesk.common.ShipmentStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "shipments")
public class Shipment {
    @Id private UUID id;
    @Column(name = "seller_id") private UUID sellerId;
    @Column(name = "quote_id") private UUID quoteId;
    @Column(name = "courier_code") private String courierCode;
    @Column(name = "from_pin") private String fromPin;
    @Column(name = "to_pin") private String toPin;
    @Column(name = "chargeable_grams") private int chargeableGrams;
    @Column(name = "tracking_no") private String trackingNo;
    @Column(name = "receiver_name") private String receiverName;
    @Column(name = "receiver_phone") private String receiverPhone;
    @Column(name = "receiver_email") private String receiverEmail;
    @Column(name = "receiver_address") private String receiverAddress;
    @Column(name = "price_paise") private long pricePaise;
    @Enumerated(EnumType.STRING) private ShipmentStatus status;
    @Column(name = "idempotency_key") private String idempotencyKey;
    @Column(name = "tracking_registered") private boolean trackingRegistered;
    @Column(name = "booking_attempts") private int bookingAttempts;
    @Column(name = "created_at") private Instant createdAt;

    protected Shipment() {}

    public Shipment(UUID sellerId, RateGateway.Quote q, Receiver r, String idempotencyKey) {
        this.id = UUID.randomUUID();
        this.sellerId = sellerId;
        this.quoteId = q.id();
        this.courierCode = q.courierCode();
        this.fromPin = q.fromPin();
        this.toPin = q.toPin();
        this.chargeableGrams = q.chargeableGrams();
        this.pricePaise = q.pricePaise();
        this.receiverName = r.name();
        this.receiverPhone = r.phone();
        this.receiverEmail = r.email();
        this.receiverAddress = r.address();
        this.status = ShipmentStatus.CREATED;
        this.idempotencyKey = idempotencyKey;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getSellerId() { return sellerId; }
    public String getCourierCode() { return courierCode; }
    public String getFromPin() { return fromPin; }
    public String getToPin() { return toPin; }
    public int getChargeableGrams() { return chargeableGrams; }
    public String getTrackingNo() { return trackingNo; }
    public String getReceiverName() { return receiverName; }
    public String getReceiverPhone() { return receiverPhone; }
    public String getReceiverEmail() { return receiverEmail; }
    public String getReceiverAddress() { return receiverAddress; }
    public long getPricePaise() { return pricePaise; }
    public ShipmentStatus getStatus() { return status; }
    public int getBookingAttempts() { return bookingAttempts; }
    public Instant getCreatedAt() { return createdAt; }
}
