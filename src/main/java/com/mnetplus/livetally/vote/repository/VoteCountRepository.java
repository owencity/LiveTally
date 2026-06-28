package com.mnetplus.livetally.vote.repository;

import com.mnetplus.livetally.vote.domain.VoteCount;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VoteCountRepository extends JpaRepository<VoteCount, Long> {
}
