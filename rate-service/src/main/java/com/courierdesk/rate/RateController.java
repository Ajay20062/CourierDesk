package com.courierdesk.rate;

import com.courierdesk.common.ApiException;
import com.courierdesk.courier.CourierClient.Parcel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Instant;
import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
public class RateController {
    record QuoteRequest(@NotBlank String fromPin, @NotBlank String toPin,
                        @Positive @DecimalMax("100") double weightKg,
                        @Positive @DecimalMax("200") double lengthCm,
                        @Positive @DecimalMax("200") double widthCm,
                        @Positive @DecimalMax("200") double heightCm) {
        Parcel parcel() {
            return new Parcel(fromPin, toPin, Weight.chargeableGrams(weightKg, lengthCm, widthCm, heightCm));
        }
    }
    record SingleRequest(@NotNull UUID sellerId, @NotBlank String courierCode, @Valid @NotNull QuoteRequest parcel) {}
    record Toggle(@NotNull Boolean enabled) {}

    private final PincodeService pincodes;
    private final QuoteService quoteService;
    private final QuoteRepository quotes;
    private final CourierRepository couriers;

    public RateController(PincodeService pincodes, QuoteService quoteService, QuoteRepository quotes,
                          CourierRepository couriers) {
        this.pincodes = pincodes;
        this.quoteService = quoteService;
        this.quotes = quotes;
        this.couriers = couriers;
    }

    @GetMapping("/api/v1/pincodes/{pin}")
    Map<String, Object> pincode(@PathVariable String pin) {
        return pincodes.find(pin)
                .map(p -> Map.<String, Object>of("pin", p.getPin(), "city", p.getCity(), "state", p.getState()))
                .orElseGet(() -> Map.of("pin", pin, "warning", "Could not verify this PIN right now. You can continue."));
    }

    @PostMapping("/api/v1/quotes")
    Map<String, Object> compare(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody QuoteRequest body) {
        var from = pincode(body.fromPin());
        var to = pincode(body.toPin());
        Parcel parcel = body.parcel();
        var results = quoteService.compare(UUID.fromString(jwt.getSubject()), parcel);
        return Map.of("from", from, "to", to, "chargeableGrams", parcel.chargeableGrams(), "quotes", results);
    }

    @GetMapping("/internal/quotes/{id}")
    Quote quote(@PathVariable UUID id, @RequestParam UUID sellerId) {
        var quote = quotes.findById(id).filter(q -> q.getSellerId().equals(sellerId))
                .orElseThrow(() -> ApiException.notFound("Quote"));
        if (quote.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.conflict("QUOTE_EXPIRED", "This quote expired. Compare prices again.");
        }
        return quote;
    }

    @PostMapping("/internal/quotes/single")
    Quote single(@Valid @RequestBody SingleRequest body) {
        pincodes.find(body.parcel().fromPin());
        pincodes.find(body.parcel().toPin());
        return quoteService.single(body.sellerId(), body.courierCode(), body.parcel().parcel());
    }

    @GetMapping("/api/v1/admin/couriers")
    List<Courier> list() { return couriers.findAll(); }

    @PatchMapping("/api/v1/admin/couriers/{code}")
    Courier toggle(@PathVariable String code, @Valid @RequestBody Toggle body) {
        var courier = couriers.findById(code).orElseThrow(() -> ApiException.notFound("Courier"));
        courier.setEnabled(body.enabled());
        return couriers.save(courier);
    }
}
