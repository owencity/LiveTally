package com.mnetplus.livetally.vote.controller;

import com.mnetplus.livetally.global.security.AuthPrincipal;
import com.mnetplus.livetally.vote.dto.VoteRequest;
import com.mnetplus.livetally.vote.dto.VoteResponse;
import com.mnetplus.livetally.vote.service.VoteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/votes")
@RequiredArgsConstructor
public class VoteController {

    private final VoteService voteService;

    /** 투표 접수. CREATED=신규 201, DUPLICATE=멱등 흡수 200. */
    @PostMapping
    public ResponseEntity<VoteResponse> vote(@AuthenticationPrincipal AuthPrincipal principal,
                                             @Valid @RequestBody VoteRequest request) {
        VoteResponse response = voteService.vote(principal.memberId(), request);
        HttpStatus status = response.status() == VoteResponse.Status.CREATED
                ? HttpStatus.CREATED
                : HttpStatus.OK;
        return ResponseEntity.status(status).body(response);
    }
}
