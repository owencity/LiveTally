package com.mnetplus.livetally.candidate.controller;

import com.mnetplus.livetally.candidate.dto.CandidateResponse;
import com.mnetplus.livetally.candidate.service.CandidateService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/candidates")
@RequiredArgsConstructor
public class CandidateController {

    private final CandidateService candidateService;

    @GetMapping
    public List<CandidateResponse> list() {
        return candidateService.listAll();
    }
}
