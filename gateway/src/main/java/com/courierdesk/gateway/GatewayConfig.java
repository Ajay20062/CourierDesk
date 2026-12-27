package com.courierdesk.gateway;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import reactor.core.publisher.Mono;

/** FR-3: every request needs a token except login, sign-up and public tracking. */
@Configuration
@EnableWebFluxSecurity
public class GatewayConfig {
    @Bean
    ReactiveJwtDecoder jwtDecoder(@Value("${app.jwt-secret}") String secret) {
        var key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return NimbusReactiveJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    SecurityWebFilterChain chain(ServerHttpSecurity http) {
        ServerAuthenticationEntryPoint unauthorized = (exchange, e) -> {
            var res = exchange.getResponse();
            res.setStatusCode(HttpStatus.UNAUTHORIZED);
            res.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            DataBuffer body = res.bufferFactory().wrap(
                    "{\"code\":\"UNAUTHORIZED\",\"message\":\"Log in to continue.\",\"fields\":{}}"
                            .getBytes(StandardCharsets.UTF_8));
            return res.writeWith(Mono.just(body));
        };
        return http.csrf(c -> c.disable())
                .authorizeExchange(a -> a
                        .pathMatchers("/api/v1/auth/**", "/api/v1/tracking/**", "/actuator/health").permitAll()
                        .pathMatchers("/api/**").authenticated()
                        .anyExchange().denyAll())
                .oauth2ResourceServer(o -> o.jwt(j -> {}).authenticationEntryPoint(unauthorized))
                .build();
    }

    /** Drops identity headers from browsers and adds a request ID. */
    @Bean
    GlobalFilter headers() {
        return (exchange, chain) -> {
            String id = UUID.randomUUID().toString().substring(0, 8);
            var request = exchange.getRequest().mutate().headers(h -> {
                h.remove("X-User-Id");
                h.remove("X-User-Role");
                h.remove("X-Internal-Key");
                h.set("X-Request-Id", id);
            }).build();
            return chain.filter(exchange.mutate().request(request).build());
        };
    }
}
