package com.krikbuzz.chat;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "chat_messages")
public class ChatMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public String matchId, name;
    public Long userId;
    @Column(length = 300) public String text;
    public Instant createdAt;

    public String getType() { return "chat"; }
}
