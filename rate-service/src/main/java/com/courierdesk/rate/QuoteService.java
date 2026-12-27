package com.courierdesk.rate;

import com.courierdesk.common.ApiException;
import com.courierdesk.courier.CourierClient.Parcel;
import com.courierdesk.courier.CourierClient.Rate;
import com.courierdesk.courier.CourierRegistry;
import com.courierdesk.courier.RateCall;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

@Service
public class QuoteService {
    private static final Logger log = LoggerFactory.getLogger(QuoteService.class);
    private static final Duration LIMIT = Duration.ofSeconds(3);

    public record Result(String courierCode, String courierName, boolean available, Quote quote) {}

    private final CourierRepository couriers;
    private final QuoteRepository quotes;
    private final CourierRegistry registry;
    private final ThreadPoolTaskExecutor quoteExecutor;

    public QuoteService(CourierRepository couriers, QuoteRepository quotes, CourierRegistry registry,
                        ThreadPoolTaskExecutor quoteExecutor) {
        this.couriers = couriers;
        this.quotes = quotes;
        this.registry = registry;
        this.quoteExecutor = quoteExecutor;
    }

    /** FR-9 / TH-1: ask every enabled courier at once. No database transaction is open here. */
    public List<Result> compare(UUID sellerId, Parcel parcel) {
        long start = System.nanoTime();
        var enabled = couriers.findAll().stream().filter(Courier::isEnabled).toList();
        Map<String, CompletableFuture<Rate>> calls = enabled.stream().collect(Collectors.toMap(
                Courier::getCode, c -> ask(c.getCode(), parcel)));
        var results = enabled.stream().map(c -> {
            Rate rate = calls.get(c.getCode()).join();
            Quote quote = rate == null ? null : quotes.save(new Quote(sellerId, c.getCode(), parcel.fromPin(),
                    parcel.toPin(), parcel.chargeableGrams(), rate.pricePaise(), rate.deliveryDays()));
            return new Result(c.getCode(), c.getName(), quote != null, quote);
        }).toList();
        log.info("Compared {} couriers in {} ms", enabled.size(), (System.nanoTime() - start) / 1_000_000);
        return results;
    }

    public Quote single(UUID sellerId, String courierCode, Parcel parcel) {
        var courier = couriers.findById(courierCode).filter(Courier::isEnabled)
                .orElseThrow(() -> ApiException.conflict("COURIER_DISABLED", "Courier " + courierCode + " is not available."));
        Rate rate = ask(courier.getCode(), parcel).join();
        if (rate == null) throw ApiException.unavailable(courier.getName() + " did not give a price.");
        return quotes.save(new Quote(sellerId, courierCode, parcel.fromPin(), parcel.toPin(),
                parcel.chargeableGrams(), rate.pricePaise(), rate.deliveryDays()));
    }

    private CompletableFuture<Rate> ask(String code, Parcel parcel) {
        Function<Throwable, Rate> failed = e -> {
            log.warn("No quote from {}: {}", code, e.getClass().getSimpleName());
            return null;
        };
        return CompletableFuture
                .supplyAsync(() -> RateCall.withRetry(registry.get(code), parcel, LIMIT), quoteExecutor)
                .orTimeout(LIMIT.toMillis(), TimeUnit.MILLISECONDS)
                .exceptionally(failed);
    }
}
