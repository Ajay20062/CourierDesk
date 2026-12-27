package com.courierdesk.common;

import java.net.http.HttpClient;
import java.time.Duration;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Service-to-service REST clients: internal key, request ID and timeouts. */
@Component
public class InternalHttp {
    private final String key;

    public InternalHttp(@Value("${app.internal-key}") String key) { this.key = key; }

    public RestClient client(String baseUrl) {
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2))
                .version(HttpClient.Version.HTTP_1_1).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(8));
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory)
                .defaultHeader(SecurityConfig.INTERNAL_HEADER, key)
                .requestInterceptor((req, body, next) -> {
                    String id = MDC.get("requestId");
                    if (id != null) req.getHeaders().set(RequestIdFilter.HEADER, id);
                    return next.execute(req, body);
                })
                .build();
    }
}
