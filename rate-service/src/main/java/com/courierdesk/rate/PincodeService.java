package com.courierdesk.rate;

import com.courierdesk.common.ApiException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class PincodeService {
    record Reply(String Status, List<Office> PostOffice) {}
    record Office(String District, String State) {}

    private final PincodeRepository pins;
    private final RestClient http;

    public PincodeService(PincodeRepository pins, @Value("${app.pincode-url}") String url) {
        this.pins = pins;
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(1)).build());
        factory.setReadTimeout(Duration.ofSeconds(2));
        this.http = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    /** Empty means the API is down and the PIN was never saved: the seller may continue. */
    public Optional<Pincode> find(String pin) {
        if (pin == null || !pin.matches("[1-9][0-9]{5}")) {
            throw ApiException.badRequest("INVALID_PIN", "A PIN code has 6 digits.");
        }
        var saved = pins.findById(pin);
        if (saved.isPresent()) return saved;
        List<Reply> replies;
        try {
            replies = http.get().uri("/pincode/{pin}", pin).retrieve()
                    .body(new ParameterizedTypeReference<List<Reply>>() {});
        } catch (RestClientException e) {
            return Optional.empty();
        }
        if (replies == null || replies.isEmpty()) return Optional.empty();
        var offices = replies.getFirst().PostOffice();
        if (offices == null || offices.isEmpty()) {
            throw ApiException.badRequest("INVALID_PIN", "PIN " + pin + " does not exist.");
        }
        var found = new Pincode(pin, offices.getFirst().District(), offices.getFirst().State());
        try {
            pins.save(found);
        } catch (DataIntegrityViolationException e) {
            // another request saved the same PIN a moment earlier
        }
        return Optional.of(found);
    }
}
