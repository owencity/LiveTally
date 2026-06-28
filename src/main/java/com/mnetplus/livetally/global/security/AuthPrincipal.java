package com.mnetplus.livetally.global.security;

/** 인증된 사용자 식별 정보(SecurityContext principal). 컨트롤러에서 @AuthenticationPrincipal 로 주입. */
public record AuthPrincipal(Long memberId, String email) {
}
