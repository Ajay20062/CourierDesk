package com.courierdesk.rate;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "quotes")
public class Quote {
    @Id private UUID id;
    @Column(name = "seller_id") private UUID sellerId;
    @Column(name = "courier_code") private String courierCode;
    @Column(name = "from_pin") private String fromPin;
    @Column(name = "to_pin") private String toPin;
    @Column(name = "chargeable_grams") private int chargeableGrams;
    @Column(name = "price_paise") private long pricePaise;
    @Column(name = "delivery_days") private int deliveryDays;
    @Column(name = "expires_at") private Instant expiresAt;

    protected Quote() {}

    public Quote(UUID sellerId, String courierCode, String fromPin, String toPin, int grams,
                 long pricePaise, int deliveryDays) {
        this.id = UUID.randomUUID();
        this.sellerId = sellerId;
        this.courierCode = courierCode;
        this.fromPin = fromPin;
        this.toPin = toPin;
        this.chargeableGrams = grams;
        this.pricePaise = pricePaise;
        this.deliveryDays = deliveryDays;
        this.expiresAt = Instant.now().plusSeconds(15 * 60); // FR-10
    }

    public UUID getId() { return id; }
    public UUID getSellerId() { return sellerId; }
    public String getCourierCode() { return courierCode; }
    public String getFromPin() { return fromPin; }
    public String getToPin() { return toPin; }
    public int getChargeableGrams() { return chargeableGrams; }
    public long getPricePaise() { return pricePaise; }
    public int getDeliveryDays() { return deliveryDays; }
    public Instant getExpiresAt() { return expiresAt; }
}
