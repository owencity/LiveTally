package com.mnetplus.livetally.ticket.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "ticket")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** member.id (FK). 엔티티 연관 대신 식별자만 보유 — 쓰기 경로 단순/경량화. */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Convert(converter = TicketTypeConverter.class)
    @Column(nullable = false)
    private TicketType type;

    @Convert(converter = TicketStatusConverter.class)
    @Column(nullable = false)
    private TicketStatus status;

    @Column(name = "issued_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime issuedAt;

    @Column(name = "expires_at")
    private OffsetDateTime expiresAt;

    public Ticket(Long userId, TicketType type) {
        this.userId = userId;
        this.type = type;
        this.status = TicketStatus.UNUSED;
    }
}
