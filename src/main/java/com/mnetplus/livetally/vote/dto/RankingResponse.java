package com.mnetplus.livetally.vote.dto;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 라이브 순위 응답. updatedAt 은 집계 캐시(vote_count) 기준 시각 → 결과적 정합성(RFC 3.2).
 * note: RFC 5.4 상 파이널 라이브 순위는 기본 비공개 정책이나, 1단계는 읽기 병목 실증을 위해 노출한다.
 */
public record RankingResponse(
        OffsetDateTime updatedAt,
        List<RankingItem> items
) {
    public record RankingItem(
            int rank,
            Long candidateId,
            String name,
            long count
    ) {
    }
}
