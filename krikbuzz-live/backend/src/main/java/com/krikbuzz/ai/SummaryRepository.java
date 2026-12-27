package com.krikbuzz.ai;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SummaryRepository extends JpaRepository<InningsSummary, Long> {
    List<InningsSummary> findTop2ByMatchIdOrderByIdDesc(String matchId);
}
