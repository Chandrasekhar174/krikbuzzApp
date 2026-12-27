package com.krikbuzz.prediction;

import java.util.List;
import org.springframework.data.jpa.repository.*;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {
    boolean existsByUserIdAndMatchIdAndGameAndInningsAndOverNo(Long userId, String matchId, int game, int innings, int overNo);
    List<Prediction> findByMatchIdAndGameAndInningsAndOverNo(String matchId, int game, int innings, int overNo);

    record Row(Long userId, String name, Long points) {}

    @Query("""
        select new com.krikbuzz.prediction.PredictionRepository$Row(u.id, u.name, sum(p.points))
        from Prediction p, User u
        where u.id = p.userId and p.matchId = ?1 and p.points is not null
        group by u.id, u.name order by sum(p.points) desc, u.name
        """)
    List<Row> leaderboard(String matchId);
}
