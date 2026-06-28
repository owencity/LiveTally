package com.mnetplus.livetally.global.error;

import org.springframework.http.HttpStatus;

/** 도메인 예외 모음 (안정적인 code 문자열은 프론트/모니터링에서 분기 기준으로 사용). */
public final class Exceptions {

    private Exceptions() {
    }

    /** 이미 가입된 이메일. */
    public static class DuplicateEmail extends ApiException {
        public DuplicateEmail(String email) {
            super(HttpStatus.CONFLICT, "DUPLICATE_EMAIL", "이미 가입된 이메일입니다: " + email);
        }
    }

    /** 로그인 실패(이메일 없음/비번 불일치). 어느 쪽인지 노출하지 않는다. */
    public static class InvalidCredentials extends ApiException {
        public InvalidCredentials() {
            super(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "이메일 또는 비밀번호가 올바르지 않습니다.");
        }
    }

    /** 사용 가능한 미사용 티켓이 없음. */
    public static class NoTicketsAvailable extends ApiException {
        public NoTicketsAvailable() {
            super(HttpStatus.CONFLICT, "NO_TICKETS", "사용 가능한 투표권이 없습니다.");
        }
    }

    /** 존재하지 않는 후보. */
    public static class CandidateNotFound extends ApiException {
        public CandidateNotFound(Long candidateId) {
            super(HttpStatus.NOT_FOUND, "CANDIDATE_NOT_FOUND", "존재하지 않는 후보입니다: " + candidateId);
        }
    }
}
