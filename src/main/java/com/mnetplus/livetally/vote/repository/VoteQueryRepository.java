package com.mnetplus.livetally.vote.repository;

import com.mnetplus.livetally.vote.domain.QVote;
import com.mnetplus.livetally.vote.repository.projection.CandidateTally;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/** QueryDSL: append-only 투표 원장을 후보별로 GROUP BY 집계 (비동기 Aggregator가 사용). */
@Repository
@RequiredArgsConstructor
public class VoteQueryRepository {

    private final JPAQueryFactory query;

    public List<CandidateTally> tallyByCandidate() {
        QVote vote = QVote.vote;
        return query
                .select(Projections.constructor(CandidateTally.class, vote.candidateId, vote.id.count()))
                .from(vote)
                .groupBy(vote.candidateId)
                .fetch();
    }
}
