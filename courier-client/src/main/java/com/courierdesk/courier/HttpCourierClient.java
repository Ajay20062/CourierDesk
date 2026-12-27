package com.courierdesk.courier;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

abstract class HttpCourierClient implements CourierClient {
    private static final Duration CALL_TIMEOUT = Duration.ofSeconds(3);
    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(2)).build();
    private final JsonMapper json = JsonMapper.builder().build();
    private final String baseUrl;
    private final String apiKey;

    HttpCourierClient(String baseUrl, String apiKey) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
    }

    JsonNode post(String path, Map<String, ?> body, Duration timeout) {
        return send(request(path, timeout).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build());
    }

    private HttpRequest.Builder request(String path, Duration timeout) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(timeout).header("X-Api-Key", apiKey);
    }

    private JsonNode send(HttpRequest request) {
        try {
            var res = http.send(request, HttpResponse.BodyHandlers.ofString());
            int s = res.statusCode();
            if (s >= 400) throw new CourierException(code() + " replied " + s, s < 500);
            return json.readTree(res.body());
        } catch (IOException e) {
            throw new CourierException(code() + " did not answer", false);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CourierException(code() + " call interrupted", false);
        }
    }

    @Override
    public void cancel(String trackingNo) {
        post("/bookings/" + trackingNo + "/cancel", Map.of(), CALL_TIMEOUT);
    }

    @Override
    public List<TrackEvent> track(String trackingNo) {
        var events = new ArrayList<TrackEvent>();
        for (JsonNode e : send(request("/track/" + trackingNo, CALL_TIMEOUT).GET().build()).path("events")) {
            events.add(new TrackEvent(e.path("status").asString(), e.path("city").asString(), e.path("time").asString()));
        }
        return events;
    }

    static Duration callTimeout() { return CALL_TIMEOUT; }
}
