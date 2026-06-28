package com.mnetplus.livetally.candidate.service;

import com.mnetplus.livetally.candidate.dto.CandidateResponse;
import com.mnetplus.livetally.candidate.repository.CandidateRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CandidateService {

    private final CandidateRepository candidateRepository;

    @Transactional(readOnly = true)
    public List<CandidateResponse> listAll() {
        return candidateRepository.findAll(Sort.by(Sort.Direction.ASC, "displayOrder")).stream()
                .map(CandidateResponse::from)
                .toList();
    }
}
