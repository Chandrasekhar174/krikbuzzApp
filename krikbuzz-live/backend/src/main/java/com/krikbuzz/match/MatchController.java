package com.krikbuzz.match;

import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class MatchController {
    private final BallRepository balls;
    public MatchController(BallRepository balls) { this.balls = balls; }

    @GetMapping("/health")
    public Map<String, String> health() { return Map.of("status", "ok"); }

    @GetMapping("/matches")
    public List<Map<String, Object>> matches() {
        long last = balls.findTopByMatchIdOrderBySeqDesc("demo").map(b -> b.seq).orElse(0L);
        return List.of(Map.of("id", "demo", "name", "India vs Australia", "status", "live", "lastSeq", last));
    }

    @GetMapping("/matches/{id}/balls")
    public Map<String, Object> since(@PathVariable String id, @RequestParam(defaultValue = "0") long since) {
        Matches.check(id);
        return Map.of("balls", balls.findByMatchIdAndSeqGreaterThanOrderBySeq(id, since));
    }
}
