package com.mnetplus.livetally.ticket.service;

import com.mnetplus.livetally.ticket.domain.Ticket;
import com.mnetplus.livetally.ticket.domain.TicketStatus;
import com.mnetplus.livetally.ticket.domain.TicketType;
import com.mnetplus.livetally.ticket.repository.TicketRepository;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 티켓 발급/조회.
 * 주의: RFC 상 "티켓 발급(일일 무료 지급 등)"의 비즈니스 규칙은 1단계 범위 밖.
 * 여기 발급 로직은 데모/부하 준비를 위한 편의 수단이다(결제 채널 추상화의 자리만 남겨둠).
 */
@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;

    @Transactional
    public void grantFreeTickets(Long memberId, int count) {
        List<Ticket> tickets = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            tickets.add(new Ticket(memberId, TicketType.FREE));
        }
        ticketRepository.saveAll(tickets);
    }

    @Transactional(readOnly = true)
    public long countUnused(Long memberId) {
        return ticketRepository.countByUserIdAndStatus(memberId, TicketStatus.UNUSED);
    }
}
