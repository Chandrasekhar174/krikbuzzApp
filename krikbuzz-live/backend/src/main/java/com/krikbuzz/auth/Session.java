package com.krikbuzz.auth;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "sessions")
public class Session {
    @Id public String token;
    public Long userId;
    public Instant expiresAt;
}
