package com.krikbuzz.match;

import jakarta.persistence.*;

@Entity
@Table(name = "balls", uniqueConstraints = @UniqueConstraint(columnNames = {"matchId", "seq"}))
public class Ball {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public String matchId;
    public long seq;
    public int game, innings, overNo, ballNo;
    public int runs, batterRuns;                    // runs includes extras
    public int totalRuns, totalWickets, legalBalls; // score after this ball
    public boolean wicket, inningsEnd;
    public String extra, batter, bowler;
    @Column(length = 300) public String commentary;

    public String getType() { return "ball"; }
    public String getOvers() { return legalBalls / 6 + "." + legalBalls % 6; }
    public double getRunRate() {
        return legalBalls == 0 ? 0 : Math.round(totalRuns * 600.0 / legalBalls) / 100.0;
    }
}
