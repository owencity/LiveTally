package com.mnetplus.livetally.vote.repository.projection;

/** 후보별 집계 결과(투표 원장 GROUP BY). */
public record CandidateTally(Long candidateId, Long count) {
}
