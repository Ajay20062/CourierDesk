package com.courierdesk.auth;

import com.courierdesk.common.ApiException;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserRepository users;
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder();
    private final JwtEncoder encoder;

    public AuthService(UserRepository users, @Value("${app.jwt-secret}") String secret) {
        this.users = users;
        var key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    public User signup(String name, String email, String password) {
        String normal = email.trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(normal)) throw ApiException.conflict("EMAIL_TAKEN", "That email already has an account.");
        try {
            return users.saveAndFlush(new User(name.trim(), normal, passwords.encode(password), "SELLER"));
        } catch (DataIntegrityViolationException e) {
            throw ApiException.conflict("EMAIL_TAKEN", "That email already has an account.");
        }
    }

    public String login(String email, String password) {
        var user = users.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .filter(u -> passwords.matches(password, u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(401, "BAD_CREDENTIALS", "Wrong email or password."));
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .claim("role", user.getRole())
                .claim("name", user.getName())
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofMinutes(60)))
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
