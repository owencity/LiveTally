package com.mnetplus.livetally.member.service;

import com.mnetplus.livetally.global.error.Exceptions;
import com.mnetplus.livetally.global.security.JwtTokenProvider;
import com.mnetplus.livetally.member.domain.Member;
import com.mnetplus.livetally.member.dto.AuthResponse;
import com.mnetplus.livetally.member.dto.LoginRequest;
import com.mnetplus.livetally.member.dto.SignupRequest;
import com.mnetplus.livetally.member.repository.MemberRepository;
import com.mnetplus.livetally.ticket.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final TicketService ticketService;

    @Value("${app.signup.free-ticket-count}")
    private int freeTicketCount;

    /**
     * 회원가입 → 토큰 발급. 데모 편의로 무료 티켓을 함께 지급한다(발급 규칙은 범위 밖).
     * 이메일 중복은 사전 검사 + DB 유니크 제약(레이스 방어)의 이중 처리.
     */
    @Transactional
    public AuthResponse signup(SignupRequest req) {
        if (memberRepository.existsByEmail(req.email())) {
            throw new Exceptions.DuplicateEmail(req.email());
        }
        Member member;
        try {
            member = memberRepository.save(
                    new Member(req.email(), passwordEncoder.encode(req.password()), req.nickname()));
        } catch (DataIntegrityViolationException e) {
            // 동시 가입 레이스: 유니크 제약이 잡음
            throw new Exceptions.DuplicateEmail(req.email());
        }
        if (freeTicketCount > 0) {
            ticketService.grantFreeTickets(member.getId(), freeTicketCount);
        }
        return issueToken(member);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        Member member = memberRepository.findByEmail(req.email())
                .orElseThrow(Exceptions.InvalidCredentials::new);
        if (!passwordEncoder.matches(req.password(), member.getPasswordHash())) {
            throw new Exceptions.InvalidCredentials();
        }
        return issueToken(member);
    }

    private AuthResponse issueToken(Member member) {
        String token = tokenProvider.createAccessToken(member.getId(), member.getEmail());
        return AuthResponse.of(token, tokenProvider.getTtlSeconds(), member.getId(), member.getNickname());
    }
}
