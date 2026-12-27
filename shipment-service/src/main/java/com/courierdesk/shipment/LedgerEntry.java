package com.courierdesk.shipment;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "wallet_ledger")
public class LedgerEntry {
    public enum Type { TOPUP, DEBIT, REFUND }

    @Id private UUID id;
    @Column(name = "seller_id") private UUID sellerId;
    @Column(name = "shipment_id") private UUID shipmentId;
    @Enumerated(EnumType.STRING) private Type type;
    @Column(name = "amount_paise") private long amountPaise;
    private String note;
    @Column(name = "created_at") private Instant createdAt;

    protected LedgerEntry() {}

    public LedgerEntry(UUID sellerId, UUID shipmentId, Type type, long amountPaise, String note) {
        this.id = UUID.randomUUID();
        this.sellerId = sellerId;
        this.shipmentId = shipmentId;
        this.type = type;
        this.amountPaise = amountPaise;
        this.note = note;
        this.createdAt = Instant.now();
    }

    public UUID getShipmentId() { return shipmentId; }
    public Type getType() { return type; }
    public long getAmountPaise() { return amountPaise; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
}
