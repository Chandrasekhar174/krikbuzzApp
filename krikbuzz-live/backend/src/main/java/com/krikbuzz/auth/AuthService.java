package com.krikbuzz.auth;

import java.security.SecureRandom;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService implements CommandLineRunner {
    private final UserRepository users;
    private final SessionRepository sessions;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SecureRandom random = new SecureRandom();
    @Value("${app.admin.email}") String adminEmail;
    @Value("${app.admin.password}") String adminPassword;

    public AuthService(UserRepository users, SessionRepository sessions) {
        this.users = users; this.sessions = sessions;
    }

    @Override
    public void run(String... args) { // creates the admin from environment variables
        if (!adminEmail.isBlank() && !adminPassword.isBlank()
                && users.findByEmail(adminEmail.toLowerCase()).isEmpty())
            create(adminEmail, adminPassword, "Admin", "admin");
    }

    public User create(String email, String password, String name, String role) {
        email = email.trim().toLowerCase();
        if (users.findByEmail(email).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        User u = new User();
        u.email = email; u.name = name; u.role = role;
        u.passwordHash = encoder.encode(password);
        return users.save(u);
    }

    public User verify(String email, String password) {
        return users.findByEmail(email.trim().toLowerCase())
            .filter(u -> encoder.matches(password, u.passwordHash))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password"));
    }

    public String issueToken(User u) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        Session s = new Session();
        s.token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        s.userId = u.id;
        s.expiresAt = Instant.now().plus(Duration.ofDays(7));
        return sessions.save(s).token;
    }

    public User require(String header) {
        if (header != null && header.startsWith("Bearer ")) {
            var user = sessions.findById(header.substring(7))
                .filter(s -> s.expiresAt.isAfter(Instant.now()))
                .flatMap(s -> users.findById(s.userId));
            if (user.isPresent()) return user.get();
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please log in");
    }

    public void requireAdmin(String header) {
        if (!"admin".equals(require(header).role))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admins only");
    }
}
