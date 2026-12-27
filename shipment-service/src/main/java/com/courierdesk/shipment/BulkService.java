package com.courierdesk.shipment;

import com.courierdesk.common.ApiException;
import com.courierdesk.common.ShipmentStatus;
import jakarta.validation.Validator;
import java.time.Instant;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class BulkService {
    private static final Logger log = LoggerFactory.getLogger(BulkService.class);
    static final List<String> COLUMNS = List.of("courier", "from_pin", "to_pin", "weight_kg", "length_cm",
            "width_cm", "height_cm", "receiver_name", "receiver_phone", "receiver_email", "receiver_address");

    private final BulkJobRepository jobs;
    private final BulkRowRepository rows;
    private final ShipmentRepository shipments;
    private final BookingService booking;
    private final RateGateway rates;
    private final ThreadPoolTaskExecutor bulkExecutor;
    private final TransactionTemplate tx;
    private final Validator validator;
    private volatile boolean resumed;

    public BulkService(BulkJobRepository jobs, BulkRowRepository rows, ShipmentRepository shipments,
                       BookingService booking, RateGateway rates, ThreadPoolTaskExecutor bulkExecutor,
                       TransactionTemplate tx, Validator validator) {
        this.jobs = jobs;
        this.rows = rows;
        this.shipments = shipments;
        this.booking = booking;
        this.rates = rates;
        this.bulkExecutor = bulkExecutor;
        this.tx = tx;
        this.validator = validator;
    }

    /** FR-18, FR-19: store the rows and return at once. */
    public BulkJob upload(UUID seller, String text) {
        var parsed = Csv.parse(text);
        if (parsed.isEmpty() || !parsed.getFirst().equals(COLUMNS)) {
            throw ApiException.badRequest("BAD_CSV", "The header row must match the sample file.");
        }
        int total = parsed.size() - 1;
        if (total < 1 || total > 500) throw ApiException.badRequest("BAD_CSV", "Upload 1 to 500 rows.");
        return tx.execute(s -> {
            var job = jobs.save(new BulkJob(seller, total));
            for (int i = 1; i <= total; i++) {
                rows.save(new BulkRow(job.getId(), i, Csv.line(parsed.get(i)).strip()));
            }
            return job;
        });
    }

    /** After a restart, unfinished rows go back to the queue. */
    @EventListener(ApplicationReadyEvent.class)
    void resume() {
        int n = rows.resumeAll();
        if (n > 0) log.info("Resuming {} unfinished bulk rows", n);
        resumed = true;
    }

    /** Feeds the bounded queue only as fast as the 10 workers can drain it. Assumes one instance. */
    @Scheduled(fixedDelay = 200)
    void dispatch() {
        if (!resumed) return;
        int free = bulkExecutor.getThreadPoolExecutor().getQueue().remainingCapacity();
        if (free == 0) return;
        for (var row : rows.findByStatusAndNextTryAtBeforeOrderByRowNo("PENDING", Instant.now(), Limit.of(free))) {
            if (rows.claim(row.getId()) == 1) bulkExecutor.execute(() -> process(row));
        }
    }

    void process(BulkRow row) {
        var job = jobs.findById(row.getJobId()).orElseThrow();
        try {
            String key = "bulk-" + row.getId(); // makes a resumed row book only once
            var shipment = shipments.findBySellerIdAndIdempotencyKey(job.getSellerId(), key).orElse(null);
            if (shipment == null) shipment = book(job.getSellerId(), row, key);
            if (shipment.getStatus() == ShipmentStatus.CREATED) {
                rows.postpone(row.getId(), Instant.now().plusSeconds(3));
            } else if (shipment.getStatus() == ShipmentStatus.BOOKING_FAILED) {
                finish(row, shipment.getId(), "The courier rejected the booking.");
            } else {
                finish(row, shipment.getId(), null);
            }
        } catch (ApiException e) {
            finish(row, null, e.getMessage());
        } catch (RuntimeException e) {
            log.warn("Bulk row {} failed: {}", row.getRowNo(), e.getClass().getSimpleName());
            finish(row, null, "Could not book this row. Check its values and upload it again.");
        }
    }

    private Shipment book(UUID seller, BulkRow row, String key) {
        var c = Csv.parse(row.getData()).getFirst();
        if (c.size() != COLUMNS.size()) throw ApiException.badRequest("BAD_ROW", "Expected " + COLUMNS.size() + " columns.");
        var receiver = new Receiver(c.get(7), c.get(8), c.get(9), c.get(10));
        var problems = validator.validate(receiver);
        if (!problems.isEmpty()) {
            var p = problems.iterator().next();
            throw ApiException.badRequest("BAD_ROW", "Receiver " + p.getPropertyPath() + " " + p.getMessage());
        }
        Map<String, Object> parcel;
        try {
            parcel = Map.of("fromPin", c.get(1), "toPin", c.get(2),
                    "weightKg", Double.parseDouble(c.get(3)), "lengthCm", Double.parseDouble(c.get(4)),
                    "widthCm", Double.parseDouble(c.get(5)), "heightCm", Double.parseDouble(c.get(6)));
        } catch (NumberFormatException e) {
            throw ApiException.badRequest("BAD_ROW", "Weight and box size must be numbers.");
        }
        var quote = rates.single(seller, c.get(0).toUpperCase(Locale.ROOT), parcel);
        return booking.book(seller, quote, receiver, key);
    }

    private void finish(BulkRow row, UUID shipment, String error) {
        String message = error == null || error.length() <= 300 ? error : error.substring(0, 300);
        tx.executeWithoutResult(s -> {
            if (rows.finish(row.getId(), error == null ? "BOOKED" : "FAILED", shipment, message) == 1) {
                jobs.count(row.getJobId(), error == null ? 1 : 0, error == null ? 0 : 1);
            }
        });
    }

    /** FR-20 */
    public String errorsCsv(UUID jobId) {
        var out = new StringBuilder(String.join(",", COLUMNS)).append(",reason\n");
        for (var row : rows.findByJobIdAndStatusOrderByRowNo(jobId, "FAILED")) {
            out.append(row.getData()).append(',').append(Csv.line(List.of(row.getError())).strip()).append('\n');
        }
        return out.toString();
    }
}
