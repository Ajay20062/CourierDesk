package com.courierdesk.shipment;

import com.courierdesk.common.ApiError;
import com.courierdesk.common.ApiException;
import com.courierdesk.common.InternalHttp;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class RateGateway {
    public record Quote(UUID id, String courierCode, String fromPin, String toPin, int chargeableGrams, long pricePaise) {}

    private final RestClient rate;

    public RateGateway(InternalHttp http, @Value("${app.rate-url}") String url) { this.rate = http.client(url); }

    public Quote quote(UUID id, UUID seller) {
        try {
            return rate.get().uri("/internal/quotes/{id}?sellerId={s}", id, seller).retrieve().body(Quote.class);
        } catch (RestClientResponseException e) {
            throw translate(e);
        }
    }

    public Quote single(UUID seller, String courierCode, Map<String, Object> parcel) {
        try {
            return rate.post().uri("/internal/quotes/single")
                    .body(Map.of("sellerId", seller, "courierCode", courierCode, "parcel", parcel))
                    .retrieve().body(Quote.class);
        } catch (RestClientResponseException e) {
            throw translate(e);
        }
    }

    private static ApiException translate(RestClientResponseException e) {
        ApiError body = null;
        try {
            body = e.getResponseBodyAs(ApiError.class);
        } catch (RuntimeException ignored) {
            // not our error format
        }
        return body == null || body.code() == null ? ApiException.unavailable("The rate service failed.")
                : new ApiException(e.getStatusCode().value(), body.code(), body.message());
    }
}
