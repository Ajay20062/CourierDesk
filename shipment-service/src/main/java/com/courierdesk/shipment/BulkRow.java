package com.courierdesk.shipment;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bulk_job_rows")
public class BulkRow {
    @Id private UUID id;
    @Column(name = "job_id") private UUID jobId;
    @Column(name = "row_no") private int rowNo;
    @Column(columnDefinition = "text") private String data;
    private String status;
    @Column(name = "shipment_id") private UUID shipmentId;
    private String error;
    @Column(name = "next_try_at") private Instant nextTryAt;

    protected BulkRow() {}

    public BulkRow(UUID jobId, int rowNo, String data) {
        this.id = UUID.randomUUID();
        this.jobId = jobId;
        this.rowNo = rowNo;
        this.data = data;
        this.status = "PENDING";
        this.nextTryAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getJobId() { return jobId; }
    public int getRowNo() { return rowNo; }
    public String getData() { return data; }
    public String getError() { return error; }
}
