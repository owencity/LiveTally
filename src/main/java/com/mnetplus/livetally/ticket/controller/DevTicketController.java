package com.mnetplus.livetally.ticket.controller;

import com.mnetplus.livetally.global.security.AuthPrincipal;
import com.mnetplus.livetally.ticket.dto.GrantTicketResponse;
import com.mnetplus.livetally.ticket.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 데모/개발 편의: 현재 사용자에게 무료 티켓을 즉시 지급한다.
 * 주의: 실제 발급(결제/일일 지급) 규칙은 1단계 범위 밖. 운영 빌드에선 비활성화/제거 대상.
 */
@RestController
@RequestMapping("/api/v1/dev/tickets")
@RequiredArgsConstructor
public class DevTicketController {

    private static final int MAX_GRANT = 1000;

    private final TicketService ticketService;

    @PostMapping
    public GrantTicketResponse grant(@AuthenticationPrincipal AuthPrincipal principal,
                                     @RequestParam(defaultValue = "10") int count) {
        int granted = Math.max(1, Math.min(count, MAX_GRANT));
        ticketService.grantFreeTickets(principal.memberId(), granted);
        return new GrantTicketResponse(granted, ticketService.countUnused(principal.memberId()));
    }
}
