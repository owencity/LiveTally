package com.mnetplus.livetally.ticket.repository;

import com.mnetplus.livetally.ticket.domain.Ticket;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    /**
     * 원자적 티켓 차감 1단계(RFC 5.2): 사용자의 미사용 티켓 1장을 잠그며 선점한다.
     * {@code FOR UPDATE SKIP LOCKED} → 동시 투표자들이 서로 다른 티켓을 집어 경합 없이 흡수.
     * 같은 트랜잭션 안에서 {@link #markUsed(Long)} 와 함께 호출되어 all-or-nothing 보장.
     */
    @Query(value = """
            SELECT id FROM ticket
            WHERE user_id = :userId AND status = 'unused'
            ORDER BY id
            FOR UPDATE SKIP LOCKED
            LIMIT 1
            """, nativeQuery = true)
    Optional<Long> findClaimableTicketId(@Param("userId") Long userId);

    /**
     * 원자적 티켓 차감 2단계: 잠근 티켓을 used 로 전환. status 가드는 이중 안전망.
     * @return 영향받은 행 수(정상 1). 0이면 이미 사용됨 → 거부.
     */
    @Modifying
    @Query(value = "UPDATE ticket SET status = 'used' WHERE id = :id AND status = 'unused'",
            nativeQuery = true)
    int markUsed(@Param("id") Long id);

    long countByUserIdAndStatus(Long userId, com.mnetplus.livetally.ticket.domain.TicketStatus status);
}
