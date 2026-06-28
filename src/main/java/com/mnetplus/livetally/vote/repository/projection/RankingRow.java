package com.mnetplus.livetally.vote.repository.projection;

import java.time.OffsetDateTime;

/** 순위 조회 결과 한 줄 (vote_count + candidate 조인). */
public record RankingRow(
        Long candidateId,
        String name,
        Integer displayOrder,
        Long count,
        OffsetDateTime updatedAt
) {
}
