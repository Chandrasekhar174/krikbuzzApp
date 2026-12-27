package com.krikbuzz.live;

import com.krikbuzz.ai.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.krikbuzz.match.*;
import com.krikbuzz.prediction.PredictionService;
import java.util.Random;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class Simulator {
    private static final String[][] BATTERS = {
        {"Rohit","Gill","Kohli","Surya","Pant","Hardik","Jadeja","Axar","Kuldeep","Bumrah","Siraj"},
        {"Head","Marsh","Smith","Maxwell","Inglis","David","Stoinis","Cummins","Starc","Zampa","Hazlewood"}};
    private static final String[][] BOWLERS = {
        {"Starc","Hazlewood","Cummins","Zampa","Stoinis"},
        {"Bumrah","Siraj","Hardik","Kuldeep","Axar"}};

    private final LiveHub hub;
    private final Commentator commentator;
    private final PredictionService predictions;
    private final Random random = new Random();
    @Value("${app.simulator}") boolean enabled;
    @org.springframework.beans.factory.annotation.Autowired Summarizer summarizer;
    private long seq;
    private int game, innings = 1, runs, wickets, legal, striker = 0, other = 1, target;

    public Simulator(LiveHub hub, BallRepository repo, Commentator commentator, PredictionService predictions) {
        this.hub = hub; this.commentator = commentator; this.predictions = predictions;
        var last = repo.findTopByMatchIdOrderBySeqDesc("demo");
        seq = last.map(b -> b.seq).orElse(0L);
        game = last.map(b -> b.game).orElse(0) + 1; // a restart begins a new game
    }

    @Scheduled(fixedRate = 2500)
    public void tick() { if (enabled) next(); }

    public synchronized Ball next() {
        if (!enabled) throw new ResponseStatusException(HttpStatus.CONFLICT, "Call the simulator instance");
        Ball b = new Ball();
        b.matchId = "demo"; b.seq = ++seq; b.game = game; b.innings = innings;
        b.overNo = legal / 6 + 1; b.ballNo = legal % 6 + 1;
        b.batter = BATTERS[innings - 1][striker];
        b.bowler = BOWLERS[innings - 1][(legal / 6) % 5];

        int r = random.nextInt(100);
        if (r >= 98) { b.extra = r == 98 ? "wide" : "noball"; b.runs = 1; }
        else {
            legal++;
            if (r >= 95) b.wicket = true;
            else b.runs = b.batterRuns = r < 35 ? 0 : r < 68 ? 1 : r < 78 ? 2 : r < 80 ? 3 : r < 90 ? 4 : 6;
        }
        runs += b.runs;
        if (b.wicket) { wickets++; striker = wickets + 1; } // 11 = all out
        if (b.batterRuns % 2 == 1) swap();
        if (b.extra == null && legal % 6 == 0) swap();

        b.totalRuns = runs; b.totalWickets = wickets; b.legalBalls = legal;
        b.inningsEnd = legal == 120 || wickets == 10 || (innings == 2 && runs > target);
        hub.publish(b);

        if (b.inningsEnd || (b.extra == null && legal % 6 == 0)) predictions.score(b);
        commentator.enqueue(b);
        if (b.inningsEnd) { summarizer.enqueue(b); nextInnings(); }
        return b;
    }

    private void swap() { int t = striker; striker = other; other = t; }

    private void nextInnings() {
        if (innings == 1) { target = runs; innings = 2; }
        else { innings = 1; game++; }
        runs = wickets = legal = striker = 0; other = 1;
    }
}
