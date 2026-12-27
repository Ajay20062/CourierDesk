package com.courierdesk.shipment;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "bulk_jobs")
public class BulkJob {
    @Id private UUID id;
    @Column(name = "seller_id") private UUID sellerId;
    private int total;
    private int booked;
    private int failed;
    private String status;

    protected BulkJob() {}

    public BulkJob(UUID sellerId, int total) {
        this.id = UUID.randomUUID();
        this.sellerId = sellerId;
        this.total = total;
        this.status = "RUNNING";
    }

    public UUID getId() { return id; }
    public UUID getSellerId() { return sellerId; }
    public int getTotal() { return total; }
    public int getBooked() { return booked; }
    public int getFailed() { return failed; }
    public String getStatus() { return status; }
}
