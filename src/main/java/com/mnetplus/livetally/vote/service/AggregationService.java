package com.mnetplus.livetally.vote.service;

import com.mnetplus.livetally.vote.domain.VoteCount;
import com.mnetplus.livetally.vote.repository.VoteCountRepository;
import com.mnetplus.livetally.vote.repository.VoteQueryRepository;
import com.mnetplus.livetally.vote.repository.projection.CandidateTally;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 비동기 집계(RFC 5.3): append-only 투표 원장을 주기적으로 GROUP BY 하여 vote_count 캐시를 갱신한다.
 * 카운트 동기 증가(UPDATE ... count+1)를 피해 핫키 직렬화 병목을 원천 차단.
 * 1단계는 캐시를 RDB(vote_count)에 둔다 → 2단계에서 Redis 로 이동.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AggregationService {

    private final VoteQueryRepository voteQueryRepository;
    private final VoteCountRepository voteCountRepository;

    /**
     * 가용성 노트: @Scheduled 는 스케줄러가 (프록시를 통해) 호출하므로 @Transactional 이 정상 적용된다.
     * 한 주기에서 예외가 나도 Spring 스케줄러가 로깅·suppress 후 다음 주기를 계속 실행하므로
     * 별도 try/catch 로 감쌀 필요가 없다(감싸면 self-invocation 으로 트랜잭션이 깨질 위험만 생긴다).
     */
    @Scheduled(fixedDelayString = "${app.aggregation.interval-ms}")
    @Transactional
    public void aggregate() {
        Map<Long, Long> counts = voteQueryRepository.tallyByCandidate().stream()
                .collect(Collectors.toMap(CandidateTally::candidateId, CandidateTally::count));

        OffsetDateTime now = OffsetDateTime.now();
        List<VoteCount> rows = voteCountRepository.findAll();
        for (VoteCount row : rows) {
            row.update(counts.getOrDefault(row.getCandidateId(), 0L), now);
        }
        // JPA dirty checking 이 flush. 후보 수가 작아(20) 전량 재계산이 단순/충분.
        log.debug("Aggregated vote counts for {} candidates", rows.size());
    }
}
