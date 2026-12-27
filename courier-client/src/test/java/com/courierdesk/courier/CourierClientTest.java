package com.courierdesk.courier;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.tomakehurst.wiremock.WireMockServer;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CourierClientTest {
    private final WireMockServer server = new WireMockServer(options().dynamicPort());
    private final CourierClient.Parcel parcel = new CourierClient.Parcel("600001", "500001", 1000);

    @BeforeEach void start() { server.start(); }
    @AfterEach void stop() { server.stop(); }

    private CourierClient bravo() { return new BravoClient(server.baseUrl(), "key"); }

    @Test
    void readsBravoFieldNames() {
        server.stubFor(post("/bravo/rates").willReturn(okJson("{\"amount_in_paise\":6200,\"eta_days\":3}")));
        assertThat(bravo().rate(parcel, Duration.ofSeconds(3))).isEqualTo(new CourierClient.Rate(6200, 3));
    }

    @Test
    void retriesServerErrorOnceButNeverA4xx() {
        server.stubFor(post("/bravo/rates").willReturn(serverError()));
        assertThatThrownBy(() -> RateCall.withRetry(bravo(), parcel, Duration.ofSeconds(3)))
                .isInstanceOf(CourierException.class);
        server.verify(2, postRequestedFor(urlEqualTo("/bravo/rates")));

        server.resetAll();
        server.stubFor(post("/bravo/rates").willReturn(badRequest()));
        assertThatThrownBy(() -> RateCall.withRetry(bravo(), parcel, Duration.ofSeconds(3)))
                .isInstanceOf(CourierException.class);
        server.verify(1, postRequestedFor(urlEqualTo("/bravo/rates")));
    }
}
