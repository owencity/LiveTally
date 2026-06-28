package com.mnetplus.livetally.vote.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/**
 * 투표 요청. 티켓은 서버가 사용자의 미사용 티켓 중 하나를 원자적으로 선점하므로 클라가 지정하지 않는다.
 * idempotencyKey: 클라가 투표 1건마다 생성하는 UUID (RFC 5.1) — 중복 요청 1회만 반영.
 */
public record VoteRequest(
        @NotNull Long candidateId,
        @NotNull UUID idempotencyKey
) {
}
