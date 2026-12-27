package com.krikbuzz.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    record Signup(@NotBlank @Email String email, @NotNull @Size(min = 6, max = 72) String password,
                  @NotBlank @Size(max = 40) String name) {}
    record Login(@NotBlank String email, @NotBlank String password) {}

    private final AuthService auth;
    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/signup")
    public Map<String, Object> signup(@Valid @RequestBody Signup r) {
        return reply(auth.create(r.email(), r.password(), r.name(), "fan")); // role is never taken from the client
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody Login r) {
        return reply(auth.verify(r.email(), r.password()));
    }

    private Map<String, Object> reply(User u) { return Map.of("token", auth.issueToken(u), "user", u); }
}
