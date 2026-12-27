package com.krikbuzz.prediction;

import jakarta.persistence.*;

@Entity
@Table(name = "predictions",
    uniqueConstraints = @UniqueConstraint(columnNames = {"userId", "matchId", "game", "innings", "overNo"}))
public class Prediction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public Long userId;
    public String matchId, bucket;
    public int game, innings, overNo;
    public Integer points; // null until the over ends
}
