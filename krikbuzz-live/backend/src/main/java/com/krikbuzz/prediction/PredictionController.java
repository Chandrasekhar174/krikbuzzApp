package com.krikbuzz.prediction;

import com.krikbuzz.auth.AuthService;
import com.krikbuzz.match.Matches;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches/{id}")
public class PredictionController {
    record Request(@Min(1) @Max(2) int innings,
                   @Min(1) @Max(20) int over,
                   @NotBlank @Pattern(regexp = "0-5|6-10|11\\+") String bucket) {}

    private final AuthService auth;
    private final PredictionService service;
    private final PredictionRepository repo;

    public PredictionController(AuthService auth, PredictionService service, PredictionRepository repo) {
        this.auth = auth; this.service = service; this.repo = repo;
    }

    @PostMapping("/predictions")
    public Prediction predict(@PathVariable String id, @Valid @RequestBody Request r,
                              @RequestHeader(value = "Authorization", required = false) String header) {
        var user = auth.require(header);
        Matches.check(id);
        return service.predict(user.id, id, r.innings(), r.over(), r.bucket());
    }

    @GetMapping("/leaderboard")
    public Map<String, Object> leaderboard(@PathVariable String id) {
        Matches.check(id);
        return Map.of("leaderboard", repo.leaderboard(id));
    }
}
