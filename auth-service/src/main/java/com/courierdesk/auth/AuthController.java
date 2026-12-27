package com.courierdesk.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class AuthController {
    record Signup(@NotBlank @Size(max = 100) String name,
                  @NotBlank @Email @Size(max = 200) String email,
                  @NotBlank @Size(min = 8, max = 70) String password) {}
    record Login(@NotBlank String email, @NotBlank String password) {}

    private final AuthService auth;
    private final UserRepository users;

    public AuthController(AuthService auth, UserRepository users) {
        this.auth = auth;
        this.users = users;
    }

    @PostMapping("/auth/signup")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Object> signup(@Valid @RequestBody Signup body) {
        var user = auth.signup(body.name(), body.email(), body.password());
        return Map.of("id", user.getId(), "email", user.getEmail());
    }

    @PostMapping("/auth/login")
    Map<String, String> login(@Valid @RequestBody Login body) {
        return Map.of("token", auth.login(body.email(), body.password()));
    }

    /** Lets the Admin pick a seller to top up. */
    @GetMapping("/admin/sellers")
    List<Map<String, Object>> sellers() {
        return users.findByRoleOrderByName("SELLER").stream()
                .map(u -> Map.<String, Object>of("id", u.getId(), "name", u.getName(), "email", u.getEmail()))
                .toList();
    }
}
