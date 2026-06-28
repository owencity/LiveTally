package com.mnetplus.livetally.vote.service;

import com.mnetplus.livetally.candidate.repository.CandidateRepository;
import com.mnetplus.livetally.global.error.Exceptions;
import com.mnetplus.livetally.vote.domain.Vote;
import com.mnetplus.livetally.vote.dto.VoteRequest;
import com.mnetplus.livetally.vote.dto.VoteResponse;
import com.mnetplus.livetally.vote.repository.VoteRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * 투표 접수 오케스트레이션 — 삼중 안전망(RFC 5.2)을 한 흐름으로 엮는다.
 * <p>
 * 에러 처리 전략:
 * <ul>
 *   <li><b>예상 가능한 모든 에러</b>(후보 없음/티켓 없음/검증/인증)는 도메인 예외로 <b>throw</b> 만 하고
 *       {@code GlobalExceptionHandler} 가 일괄 매핑한다. 여기서 잡지 않는다.</li>
 *   <li>아래 단 하나의 {@code catch} 는 에러 처리가 아니라 <b>멱등성 비즈니스 로직</b>이다:
 *       동시에 같은 멱등성 키로 들어온 진짜 레이스에서 DB 유니크가 패자를 막으면, 그 패자를
 *       에러가 아니라 "이미 접수됨(DUPLICATE)"으로 흡수한다. 이 변환은 키 문맥이 있는 이 자리에서만 가능.
 *       (insert-or-get: Spring 표준 멱등성 패턴)</li>
 * </ul>
 * 트랜잭션 경계는 {@link VoteWriter} 에 위임한다 — 충돌 시 그 트랜잭션이 완전히 롤백된 뒤
 * 기존 결과를 새 트랜잭션으로 읽기 위해, 이 메서드는 의도적으로 트랜잭션 밖에 둔다.
 */
@Service
@RequiredArgsConstructor
public class VoteService {

    private final VoteRepository voteRepository;
    private final VoteWriter voteWriter;
    private final CandidateRepository candidateRepository;

    public VoteResponse vote(Long memberId, VoteRequest req) {
        UUID key = req.idempotencyKey();

        // (1) 멱등성 빠른 경로(최적화). 진짜 보증은 DB 유니크 제약이다.
        Vote existing = voteRepository.findByIdempotencyKey(key).orElse(null);
        if (existing != null) {
            return VoteResponse.from(VoteResponse.Status.DUPLICATE, existing);
        }

        // (2) 후보 검증 — FK 위반(409)보다 명시적 404 가 낫다
        if (!candidateRepository.existsById(req.candidateId())) {
            throw new Exceptions.CandidateNotFound(req.candidateId());
        }

        // (3) 쓰기. 동시 중복(레이스)만 여기서 멱등 흡수, 그 외 예외는 전부 위로.
        try {
            Vote vote = voteWriter.write(memberId, req.candidateId(), key);
            return VoteResponse.from(VoteResponse.Status.CREATED, vote);
        } catch (DataIntegrityViolationException raceOnUniqueKey) {
            return voteRepository.findByIdempotencyKey(key)
                    .map(v -> VoteResponse.from(VoteResponse.Status.DUPLICATE, v))
                    .orElseThrow(() -> raceOnUniqueKey); // 멱등성 외 충돌이면 글로벌 핸들러로
        }
    }
}
