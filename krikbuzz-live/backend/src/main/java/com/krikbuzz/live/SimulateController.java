package com.krikbuzz.live;

import com.krikbuzz.auth.AuthService;
import com.krikbuzz.match.*;
import org.springframework.web.bind.annotation.*;

@RestController
public class SimulateController {
    private final AuthService auth;
    private final Simulator simulator;
    public SimulateController(AuthService auth, Simulator simulator) { this.auth = auth; this.simulator = simulator; }

    @PostMapping("/api/matches/{id}/simulate")
    public Ball simulate(@PathVariable String id,
                         @RequestHeader(value = "Authorization", required = false) String header) {
        auth.requireAdmin(header);
        Matches.check(id);
        return simulator.next();
    }
}
