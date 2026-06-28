package com.mnetplus.livetally.vote.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 비동기 집계 결과(캐시). 1단계는 RDB에 둔다(2단계에서 Redis로 이동). */
@Entity
@Table(name = "vote_count")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VoteCount {

    @Id
    @Column(name = "candidate_id")
    private Long candidateId;

    @Column(nullable = false)
    private long count;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public VoteCount(Long candidateId, long count, OffsetDateTime updatedAt) {
        this.candidateId = candidateId;
        this.count = count;
        this.updatedAt = updatedAt;
    }

    public void update(long count, OffsetDateTime updatedAt) {
        this.count = count;
        this.updatedAt = updatedAt;
    }
}
