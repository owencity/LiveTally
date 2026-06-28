package com.mnetplus.livetally.vote.dto;

import com.mnetplus.livetally.vote.domain.Vote;
import java.time.OffsetDateTime;
import java.util.UUID;

public record VoteResponse(
        Status status,
        Long voteId,
        Long candidateId,
        Long ticketId,
        UUID idempotencyKey,
        OffsetDateTime createdAt
) {
    public enum Status {
        /** 이번 요청으로 새로 접수됨. */
        CREATED,
        /** 동일 멱등성 키로 이미 접수된 표 — 재처리 없이 기존 결과 반환. */
        DUPLICATE
    }

    public static VoteResponse from(Status status, Vote vote) {
        return new VoteResponse(status, vote.getId(), vote.getCandidateId(),
                vote.getTicketId(), vote.getIdempotencyKey(), vote.getCreatedAt());
    }
}
