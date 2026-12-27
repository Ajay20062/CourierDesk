package com.courierdesk.shipment;

import com.courierdesk.common.ApiException;
import com.courierdesk.common.ShipmentStatus;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class ShipmentController {
    record BookRequest(@NotNull UUID quoteId, @Valid @NotNull Receiver receiver) {}
    record Topup(@Positive @Max(100_000_000) long amountPaise, @NotBlank @Size(max = 200) String note) {}
    record StatusChange(@NotNull ShipmentStatus status) {}

    private final ShipmentRepository shipments;
    private final BookingService booking;
    private final BulkService bulk;
    private final BulkJobRepository jobs;
    private final WalletService wallet;
    private final LedgerRepository ledger;
    private final RateGateway rates;

    public ShipmentController(ShipmentRepository shipments, BookingService booking, BulkService bulk,
                              BulkJobRepository jobs, WalletService wallet, LedgerRepository ledger,
                              RateGateway rates) {
        this.shipments = shipments;
        this.booking = booking;
        this.bulk = bulk;
        this.jobs = jobs;
        this.wallet = wallet;
        this.ledger = ledger;
        this.rates = rates;
    }

    private static UUID user(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }

    @PostMapping("/api/v1/shipments")
    @ResponseStatus(HttpStatus.CREATED)
    Shipment book(@AuthenticationPrincipal Jwt jwt,
                  @RequestHeader(value = "Idempotency-Key", required = false) String key,
                  @Valid @RequestBody BookRequest body) {
        if (key == null || key.isBlank() || key.length() > 80) {
            throw ApiException.badRequest("IDEMPOTENCY_KEY_REQUIRED", "Send an Idempotency-Key header.");
        }
        UUID seller = user(jwt);
        // a repeat must succeed even after the quote expired
        var existing = shipments.findBySellerIdAndIdempotencyKey(seller, key);
        if (existing.isPresent()) return existing.get();
        return booking.book(seller, rates.quote(body.quoteId(), seller), body.receiver(), key);
    }

    @GetMapping("/api/v1/shipments")
    Map<String, Object> list(@AuthenticationPrincipal Jwt jwt,
                             @RequestParam(required = false) ShipmentStatus status,
                             @RequestParam(required = false) String courier,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "20") int size) {
        UUID seller = user(jwt);
        var zone = ZoneId.of("Asia/Kolkata");
        Specification<Shipment> spec = (root, query, cb) -> {
            var all = new ArrayList<Predicate>();
            all.add(cb.equal(root.get("sellerId"), seller));
            if (status != null) all.add(cb.equal(root.get("status"), status));
            if (courier != null && !courier.isBlank()) all.add(cb.equal(root.get("courierCode"), courier));
            if (from != null) all.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from.atStartOfDay(zone).toInstant()));
            if (to != null) all.add(cb.lessThan(root.get("createdAt"), to.plusDays(1).atStartOfDay(zone).toInstant()));
            return cb.and(all.toArray(Predicate[]::new));
        };
        var result = shipments.findAll(spec, PageRequest.of(Math.max(0, page),
                Math.min(Math.max(1, size), 100), Sort.by(Sort.Direction.DESC, "createdAt")));
        return Map.of("items", result.getContent(), "page", result.getNumber(),
                "totalPages", result.getTotalPages(), "total", result.getTotalElements());
    }

    @GetMapping("/api/v1/shipments/summary")
    Map<String, Long> summary(@AuthenticationPrincipal Jwt jwt) {
        var counts = new LinkedHashMap<String, Long>();
        shipments.countByStatus(user(jwt)).forEach(r -> counts.put(r[0].toString(), (Long) r[1]));
        return counts;
    }

    @GetMapping("/api/v1/shipments/{id}")
    Shipment get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return shipments.findByIdAndSellerId(id, user(jwt)).orElseThrow(() -> ApiException.notFound("Shipment"));
    }

    @PostMapping("/api/v1/shipments/{id}/cancel")
    Shipment cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return booking.cancel(user(jwt), id);
    }

    @PostMapping(value = "/api/v1/bulk-jobs", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    Map<String, Object> upload(@AuthenticationPrincipal Jwt jwt, @RequestPart("file") MultipartFile file)
            throws IOException {
        var job = bulk.upload(user(jwt), new String(file.getBytes(), StandardCharsets.UTF_8));
        return Map.of("id", job.getId());
    }

    @GetMapping("/api/v1/bulk-jobs/{id}")
    BulkJob job(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return jobs.findByIdAndSellerId(id, user(jwt)).orElseThrow(() -> ApiException.notFound("Job"));
    }

    @GetMapping(value = "/api/v1/bulk-jobs/{id}/errors", produces = "text/csv")
    ResponseEntity<String> errors(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        job(jwt, id);
        return ResponseEntity.ok().header("Content-Disposition", "attachment; filename=failed-rows.csv")
                .body(bulk.errorsCsv(id));
    }

    @GetMapping("/api/v1/wallet")
    Map<String, Object> wallet(@AuthenticationPrincipal Jwt jwt) {
        UUID seller = user(jwt);
        return Map.of("balancePaise", ledger.balance(seller),
                "ledger", ledger.findTop200BySellerIdOrderByCreatedAtDesc(seller));
    }

    @PostMapping("/api/v1/admin/wallets/{sellerId}/topup")
    Map<String, Long> topup(@PathVariable UUID sellerId, @Valid @RequestBody Topup body) {
        wallet.topup(sellerId, body.amountPaise(), body.note());
        return Map.of("balancePaise", ledger.balance(sellerId));
    }

    @PostMapping("/internal/shipments/{id}/status")
    void status(@PathVariable UUID id, @Valid @RequestBody StatusChange body) {
        booking.applyStatus(id, body.status());
    }
}
