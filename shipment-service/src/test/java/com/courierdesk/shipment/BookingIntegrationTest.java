package com.courierdesk.shipment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.courierdesk.common.ShipmentStatus;
import com.courierdesk.courier.CourierClient;
import com.courierdesk.courier.CourierException;
import com.courierdesk.courier.CourierRegistry;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Booking, refund and TH-4 against a real PostgreSQL. Needs Docker. */
@SpringBootTest
@ActiveProfiles("local")
@Testcontainers
class BookingIntegrationTest {
    @Container @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    @MockitoBean CourierRegistry couriers;
    @Autowired BookingService booking;
    @Autowired WalletService wallet;
    @Autowired LedgerRepository ledger;

    private final CourierClient client = mock(CourierClient.class);
    private final Receiver receiver = new Receiver("Asha", "9876543210", "a@example.com", "12 Lake Road");
    private UUID seller;

    @BeforeEach
    void setUp() {
        seller = UUID.randomUUID();
        when(couriers.get(any())).thenReturn(client);
        when(client.book(any(), any())).thenAnswer(i -> "AL-" + i.getArgument(0, String.class).substring(0, 30));
        wallet.topup(seller, 50_000, "test");
    }

    private RateGateway.Quote quote() {
        return new RateGateway.Quote(UUID.randomUUID(), "ALPHA", "600001", "500001", 500, 10_000);
    }

    @Test
    void sameKeyBooksOnce() {
        var first = booking.book(seller, quote(), receiver, "k1");
        var second = booking.book(seller, quote(), receiver, "k1");
        assertThat(second.getId()).isEqualTo(first.getId());
        assertThat(first.getStatus()).isEqualTo(ShipmentStatus.BOOKED);
        assertThat(ledger.balance(seller)).isEqualTo(40_000);
    }

    @Test
    void rejectedBookingIsRefunded() {
        when(client.book(any(), any())).thenThrow(new CourierException("rejected", true));
        var shipment = booking.book(seller, quote(), receiver, "k2");
        assertThat(shipment.getStatus()).isEqualTo(ShipmentStatus.BOOKING_FAILED);
        assertThat(ledger.balance(seller)).isEqualTo(50_000);
    }

    @Test
    void tenBookingsAtOnceOnFiveHundredRupees() throws Exception {
        var pool = Executors.newFixedThreadPool(10);
        var go = new CountDownLatch(1);
        var results = new ArrayList<Future<?>>();
        for (int i = 0; i < 10; i++) {
            String key = "c" + i;
            results.add(pool.submit(() -> {
                go.await();
                return booking.book(seller, quote(), receiver, key);
            }));
        }
        go.countDown();
        int succeeded = 0;
        for (var result : results) {
            try {
                result.get();
                succeeded++;
            } catch (java.util.concurrent.ExecutionException expected) {
                assertThat(expected.getCause()).hasMessageContaining("Wallet balance");
            }
        }
        pool.shutdown();
        assertThat(succeeded).isEqualTo(5);
        assertThat(ledger.balance(seller)).isZero();
    }
}
