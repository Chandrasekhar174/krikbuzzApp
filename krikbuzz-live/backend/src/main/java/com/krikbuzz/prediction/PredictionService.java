package com.krikbuzz.prediction;

import com.krikbuzz.live.LiveHub;
import com.krikbuzz.match.*;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PredictionService {
    private static final List<String> BUCKETS = List.of("0-5", "6-10", "11+");
    private final PredictionRepository predictions;
    private final BallRepository balls;
    private final LiveHub hub;

    public PredictionService(PredictionRepository predictions, BallRepository balls, LiveHub hub) {
        this.predictions = predictions; this.balls = balls; this.hub = hub;
    }

    public Prediction predict(Long userId, String matchId, int innings, int over, String bucket) {
        if (!BUCKETS.contains(bucket) || innings < 1 || innings > 2 || over < 1 || over > 20)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid innings, over or bucket");
        synchronized (hub) { // no ball can be published between the check and the save
            Ball last = balls.findTopByMatchIdOrderBySeqDesc(matchId).orElse(null);
            int game = 1;
            if (last != null) {
                boolean gameOver = last.inningsEnd && last.innings == 2;
                game = gameOver ? last.game + 1 : last.game;
                boolean started = !gameOver && (innings < last.innings || (innings == last.innings
                        && (last.inningsEnd || over <= last.overNo)));
                if (started) throw new ResponseStatusException(HttpStatus.CONFLICT, "That over is locked");
            }
            if (predictions.existsByUserIdAndMatchIdAndGameAndInningsAndOverNo(userId, matchId, game, innings, over))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "You already predicted this over");
            Prediction p = new Prediction();
            p.userId = userId; p.matchId = matchId; p.game = game;
            p.innings = innings; p.overNo = over; p.bucket = bucket;
            try {
                // The database unique key is the final guard when two app instances
                // accept the same user's prediction at the same time.
                return predictions.saveAndFlush(p);
            } catch (DataIntegrityViolationException duplicate) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You already predicted this over", duplicate);
            }
        }
    }

    public void score(Ball end) {
        var open = predictions.findByMatchIdAndGameAndInningsAndOverNo(end.matchId, end.game, end.innings, end.overNo);
        if (open.isEmpty()) return;
        int runs = balls.findByMatchIdAndGameAndInningsAndOverNo(end.matchId, end.game, end.innings, end.overNo)
                .stream().mapToInt(b -> b.runs).sum();
        int actual = runs <= 5 ? 0 : runs <= 10 ? 1 : 2;
        for (Prediction p : open) {
            int gap = Math.abs(BUCKETS.indexOf(p.bucket) - actual);
            p.points = gap == 0 ? 10 : gap == 1 ? 3 : 0;
        }
        predictions.saveAll(open);
        hub.broadcast(end.matchId, Map.of("type", "leaderboard", "leaderboard", predictions.leaderboard(end.matchId)));
    }
}
