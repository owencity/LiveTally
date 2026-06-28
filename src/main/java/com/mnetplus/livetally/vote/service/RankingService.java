package com.mnetplus.livetally.vote.service;

import com.mnetplus.livetally.vote.dto.RankingResponse;
import com.mnetplus.livetally.vote.dto.RankingResponse.RankingItem;
import com.mnetplus.livetally.vote.repository.RankingQueryRepository;
import com.mnetplus.livetally.vote.repository.projection.RankingRow;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 라이브 순위 읽기. 1단계는 캐시 없이 이 경로가 매 요청 RDB(vote_count)를 직접 조회한다
 * = 의도된 읽기 병목(부하 테스트 대상). 2단계에서 Redis 캐시로 대체된다.
 */
@Service
@RequiredArgsConstructor
public class RankingService {

    private final RankingQueryRepository rankingQueryRepository;

    @Transactional(readOnly = true)
    public RankingResponse getRanking() {
        List<RankingRow> rows = rankingQueryRepository.findRanking();

        List<RankingItem> items = new ArrayList<>(rows.size());
        OffsetDateTime updatedAt = null;
        int rank = 1;
        for (RankingRow row : rows) {
            items.add(new RankingItem(rank++, row.candidateId(), row.name(),
                    row.count() == null ? 0L : row.count()));
            if (row.updatedAt() != null && (updatedAt == null || row.updatedAt().isAfter(updatedAt))) {
                updatedAt = row.updatedAt();
            }
        }
        return new RankingResponse(updatedAt, items);
    }
}
