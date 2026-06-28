package com.mnetplus.livetally.candidate.dto;

import com.mnetplus.livetally.candidate.domain.Candidate;

public record CandidateResponse(Long id, String name, int displayOrder) {
    public static CandidateResponse from(Candidate c) {
        return new CandidateResponse(c.getId(), c.getName(), c.getDisplayOrder());
    }
}
