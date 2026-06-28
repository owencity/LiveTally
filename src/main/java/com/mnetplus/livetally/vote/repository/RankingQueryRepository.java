package com.mnetplus.livetally.vote.repository;

import com.mnetplus.livetally.candidate.domain.QCandidate;
import com.mnetplus.livetally.vote.domain.QVoteCount;
import com.mnetplus.livetally.vote.repository.projection.RankingRow;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * QueryDSL: 집계 캐시(vote_count) + 후보를 조인해 순위를 읽는다.
 * 1단계는 캐시 없이 매 요청 이 쿼리가 RDB를 직접 때린다 = 의도된 읽기 병목(부하 테스트 대상).
 */
@Repository
@RequiredArgsConstructor
public class RankingQueryRepository {

    private final JPAQueryFactory query;

    public List<RankingRow> findRanking() {
        QVoteCount voteCount = QVoteCount.voteCount;
        QCandidate candidate = QCandidate.candidate;
        return query
                .select(Projections.constructor(RankingRow.class,
                        candidate.id, candidate.name, candidate.displayOrder,
                        voteCount.count, voteCount.updatedAt))
                .from(voteCount)
                .join(candidate).on(candidate.id.eq(voteCount.candidateId))
                .orderBy(voteCount.count.desc(), candidate.displayOrder.asc())
                .fetch();
    }
}
