package com.krikbuzz.ai;

import com.krikbuzz.live.LiveHub;
import com.krikbuzz.match.*;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class Commentator {
    private final Queue<Ball> queue = new ConcurrentLinkedQueue<>();
    private final Llm llm;
    private final BallRepository balls;
    private final LiveHub hub;

    public Commentator(Llm llm, BallRepository balls, LiveHub hub) {
        this.llm = llm; this.balls = balls; this.hub = hub;
    }

    public void enqueue(Ball b) { queue.add(b); }

    // One request for several balls keeps API usage low.
    @Scheduled(fixedDelay = 8000)
    public void run() {
        List<Ball> batch = new ArrayList<>();
        while (batch.size() < 10 && !queue.isEmpty()) batch.add(queue.poll());
        if (batch.isEmpty()) return;

        StringBuilder prompt = new StringBuilder(
            "Write exactly one short line of cricket commentary for each delivery below, in order, "
            + "one per line, no numbering. Use only the facts given. Do not invent anything.\n");
        batch.forEach(b -> prompt.append(facts(b)).append('\n'));

        String[] lines = llm.ask(prompt.toString())
            .map(t -> t.lines().filter(l -> !l.isBlank()).toArray(String[]::new))
            .orElse(new String[0]);

        for (int i = 0; i < batch.size(); i++) {
            Ball b = batch.get(i);
            String line = lines.length == batch.size() ? lines[i].trim() : facts(b);
            b.commentary = line.substring(0, Math.min(line.length(), 300));
            balls.save(b);
            hub.broadcast(b.matchId, Map.of("type", "commentary", "seq", b.seq, "text", b.commentary));
        }
    }

    private String facts(Ball b) {
        String result = b.wicket ? "OUT" : b.extra != null ? b.extra + ", 1 run" : b.runs + " run(s)";
        return b.bowler + " to " + b.batter + ": " + result;
    }
}
