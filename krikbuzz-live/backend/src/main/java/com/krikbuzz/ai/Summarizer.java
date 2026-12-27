package com.krikbuzz.ai;

import com.krikbuzz.live.LiveHub;
import com.krikbuzz.match.*;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.*;

@RestController
public class Summarizer {
    private final Queue<Ball> ended = new ConcurrentLinkedQueue<>();
    private final BallRepository balls;
    private final SummaryRepository summaries;
    private final Llm llm;
    private final LiveHub hub;

    public Summarizer(BallRepository balls, SummaryRepository summaries, Llm llm, LiveHub hub) {
        this.balls = balls; this.summaries = summaries; this.llm = llm; this.hub = hub;
    }

    public void enqueue(Ball last) { ended.add(last); }

    @GetMapping("/api/matches/{id}/summary")
    public Map<String, Object> list(@PathVariable String id) {
        Matches.check(id);
        return Map.of("summaries", summaries.findTop2ByMatchIdOrderByIdDesc(id));
    }

    @Scheduled(fixedDelay = 2000)
    public void run() {
        Ball end = ended.poll();
        if (end == null) return;
        var all = balls.findByMatchIdAndGameOrderBySeq(end.matchId, end.game).stream()
            .filter(b -> b.innings == end.innings).toList();
        var runs = all.stream().collect(Collectors.groupingBy(b -> b.batter, Collectors.summingInt(b -> b.batterRuns)));
        var wickets = all.stream().collect(Collectors.groupingBy(b -> b.bowler, Collectors.summingInt(b -> b.wicket ? 1 : 0)));
        var overs = all.stream().collect(Collectors.groupingBy(b -> b.overNo, Collectors.summingInt(b -> b.runs)));
        var bat = Collections.max(runs.entrySet(), Map.Entry.comparingByValue());
        var bowl = Collections.max(wickets.entrySet(), Map.Entry.comparingByValue());
        var over = Collections.max(overs.entrySet(), Map.Entry.comparingByValue());

        String score = end.totalRuns + "/" + end.totalWickets + " in " + end.getOvers() + " overs";
        InningsSummary s = new InningsSummary();
        s.matchId = end.matchId; s.game = end.game; s.innings = end.innings;
        s.highlightText = String.join("\n",
            "Top scorer: " + bat.getKey() + " (" + bat.getValue() + ")",
            "Best bowler: " + bowl.getKey() + " (" + bowl.getValue() + " wickets)",
            "Biggest over: over " + over.getKey() + " (" + over.getValue() + " runs)");
        String text = llm.ask("Summarise this cricket innings in two sentences. Use only these facts, invent nothing.\n"
            + "Score: " + score + "\n" + s.highlightText).orElse("The innings closed at " + score + ".");
        s.text = text.substring(0, Math.min(text.length(), 600));
        summaries.save(s);
        hub.broadcast(s.matchId, s);
    }
}
