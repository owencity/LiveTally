package com.mnetplus.livetally.vote.controller;

import com.mnetplus.livetally.vote.dto.RankingResponse;
import com.mnetplus.livetally.vote.service.RankingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ranking")
@RequiredArgsConstructor
public class RankingController {

    private final RankingService rankingService;

    /** 라이브 순위(집계 캐시 기반, 결과적 정합성). 1단계: 캐시 없이 RDB 직접 조회 = 읽기 병목 실증 지점. */
    @GetMapping
    public RankingResponse ranking() {
        return rankingService.getRanking();
    }
}
