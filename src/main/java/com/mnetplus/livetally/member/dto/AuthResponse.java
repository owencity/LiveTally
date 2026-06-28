package com.mnetplus.livetally.member.dto;

/** 로그인/가입 응답. 단기 액세스 토큰 1개(refresh 없음). */
public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        Long memberId,
        String nickname
) {
    public static AuthResponse of(String accessToken, long ttl, Long memberId, String nickname) {
        return new AuthResponse(accessToken, "Bearer", ttl, memberId, nickname);
    }
}
