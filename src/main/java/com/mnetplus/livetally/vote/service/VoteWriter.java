package com.mnetplus.livetally.vote.service;

import com.mnetplus.livetally.global.error.Exceptions;
import com.mnetplus.livetally.ticket.repository.TicketRepository;
import com.mnetplus.livetally.vote.domain.Vote;
import com.mnetplus.livetally.vote.repository.VoteRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 투표 쓰기의 트랜잭션 경계.
 * "티켓 원자적 차감 + vote INSERT" 를 한 트랜잭션으로 묶어 all-or-nothing 을 보장한다.
 * <p>
 * 멱등성 키 충돌(동시 중복 요청)로 INSERT 가 유니크 제약에 걸리면 이 트랜잭션 전체가 롤백되어
 * <b>선점했던 티켓도 함께 풀린다</b> → 티켓이 헛소모되지 않음. (상위 {@link VoteService} 가 흡수)
 */
@Component
@RequiredArgsConstructor
public class VoteWriter {

    private final TicketRepository ticketRepository;
    private final VoteRepository voteRepository;

    @Transactional
    public Vote write(Long memberId, Long candidateId, UUID idempotencyKey) {
        // 1) 미사용 티켓 1장 선점 (FOR UPDATE SKIP LOCKED)
        Long ticketId = ticketRepository.findClaimableTicketId(memberId)
                .orElseThrow(Exceptions.NoTicketsAvailable::new);

        // 2) 원자적 차감 — 영향행 1 확인 (RFC 5.2)
        int updated = ticketRepository.markUsed(ticketId);
        if (updated == 0) {
            throw new Exceptions.NoTicketsAvailable();
        }

        // 3) append-only INSERT (idempotency_key / ticket_id UNIQUE 가 최종 봉인)
        //    saveAndFlush: 유니크 충돌을 커밋 시점이 아니라 여기서 결정적으로 발생시킨다
        //    → 충돌 시 이 트랜잭션 전체 롤백(=선점 티켓 해제)이 보장됨.
        return voteRepository.saveAndFlush(new Vote(ticketId, candidateId, idempotencyKey));
    }
}
