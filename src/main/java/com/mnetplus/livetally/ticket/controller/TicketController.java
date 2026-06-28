package com.mnetplus.livetally.ticket.controller;

import com.mnetplus.livetally.global.security.AuthPrincipal;
import com.mnetplus.livetally.ticket.dto.TicketBalanceResponse;
import com.mnetplus.livetally.ticket.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @GetMapping("/me")
    public TicketBalanceResponse myBalance(@AuthenticationPrincipal AuthPrincipal principal) {
        return new TicketBalanceResponse(ticketService.countUnused(principal.memberId()));
    }
}
