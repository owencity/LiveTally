package com.mnetplus.livetally.vote.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * append-only 투표 원장 (RFC 5.3 / 6).
 * ticket_id UNIQUE(이중사용) · idempotency_key UNIQUE(멱등성) 으로 DB 레벨 봉인.
 */
@Entity
@Table(name = "vote")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Vote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ticket_id", nullable = false)
    private Long ticketId;

    @Column(name = "candidate_id", nullable = false)
    private Long candidateId;

    @Column(name = "idempotency_key", nullable = false, updatable = false)
    private UUID idempotencyKey;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    public Vote(Long ticketId, Long candidateId, UUID idempotencyKey) {
        this.ticketId = ticketId;
        this.candidateId = candidateId;
        this.idempotencyKey = idempotencyKey;
    }
}
