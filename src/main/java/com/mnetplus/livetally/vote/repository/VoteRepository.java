package com.mnetplus.livetally.vote.repository;

import com.mnetplus.livetally.vote.domain.Vote;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VoteRepository extends JpaRepository<Vote, Long> {

    /** 멱등성 조회(5.1): 동일 키 재요청 시 저장된 결과를 그대로 반환하기 위함. */
    Optional<Vote> findByIdempotencyKey(UUID idempotencyKey);
}
