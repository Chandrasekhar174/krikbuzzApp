package com.krikbuzz.match;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BallRepository extends JpaRepository<Ball, Long> {
    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeq(String matchId, long seq);
    Optional<Ball> findTopByMatchIdOrderBySeqDesc(String matchId);
    List<Ball> findByMatchIdAndGameOrderBySeq(String matchId, int game);
    List<Ball> findByMatchIdAndGameAndInningsAndOverNo(String matchId, int game, int innings, int overNo);
}
