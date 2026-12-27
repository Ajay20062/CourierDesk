package com.courierdesk.rate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.courierdesk.courier.CourierClient;
import com.courierdesk.courier.CourierRegistry;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** TH-1 proof: 0.8 + 1.5 + 2.5 s of courier time must finish in under 3.5 s. */
class QuoteServiceTest {
    private static CourierClient slow(String code, long millis) {
        var client = mock(CourierClient.class);
        when(client.code()).thenReturn(code);
        when(client.rate(any(), any(Duration.class))).thenAnswer(i -> {
            Thread.sleep(millis);
            return new CourierClient.Rate(1000, 2);
        });
        return client;
    }

    private static Courier courier(String code) {
        var courier = mock(Courier.class);
        when(courier.getCode()).thenReturn(code);
        when(courier.getName()).thenReturn(code);
        when(courier.isEnabled()).thenReturn(true);
        return courier;
    }

    @Test
    void asksAllCouriersAtOnce() {
        var couriers = mock(CourierRepository.class);
        var all = List.of(courier("A"), courier("B"), courier("C"));
        when(couriers.findAll()).thenReturn(all);
        var quotes = mock(QuoteRepository.class);
        when(quotes.save(any())).thenAnswer(i -> i.getArgument(0));
        var pool = new ThreadPoolTaskExecutor();
        pool.setCorePoolSize(3);
        pool.initialize();
        var registry = new CourierRegistry(List.of(slow("A", 800), slow("B", 1500), slow("C", 2500)));
        var service = new QuoteService(couriers, quotes, registry, pool);

        long start = System.nanoTime();
        var results = service.compare(UUID.randomUUID(), new CourierClient.Parcel("600001", "500001", 500));
        long millis = (System.nanoTime() - start) / 1_000_000;
        pool.shutdown();

        assertThat(results).allMatch(QuoteService.Result::available);
        assertThat(millis).isLessThan(3500);
    }
}
