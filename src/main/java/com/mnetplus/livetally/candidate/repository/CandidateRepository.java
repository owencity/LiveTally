package com.mnetplus.livetally.candidate.repository;

import com.mnetplus.livetally.candidate.domain.Candidate;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {
}
