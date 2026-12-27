package com.krikbuzz.ai;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "innings_summaries")
public class InningsSummary {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public String matchId;
    public int game, innings;
    @Column(length = 600) public String text;
    @JsonIgnore @Column(length = 600) public String highlightText;

    public String getType() { return "summary"; }
    public List<String> getHighlights() { return List.of(highlightText.split("\n")); }
}
