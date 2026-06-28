# Live Tally — 아키텍처 & 핵심 로직 인계 문서

> 코드를 처음 읽는 사람을 위한 지도. **폴더 구조 → 요청 흐름 → 중요 알고리즘 → 정합성 장치** 순.
> 설계 배경은 [voting-system-rfc.md](voting-system-rfc.md), 실행법은 [../README.md](../README.md).

---

## 1. 패키지 구조 (도메인형 + 계층형 혼합)

상위는 **기능(feature)** 으로, 각 기능 안은 **MVC2 계층(controller/service/repository/domain/dto)** 으로 나눈다.
기능 단위로 응집 → 시스템이 커지면 통째로 떼어내기 쉽다.

```
com.mnetplus.livetally
├─ LiveTallyApplication        @EnableScheduling (집계 스케줄러 켜는 진입점)
│
├─ global/                     기능 공통 (횡단 관심사)
│  ├─ config/QuerydslConfig    JPAQueryFactory 빈
│  ├─ security/                JWT 인증 (access-token 단독, refresh 없음)
│  │  ├─ SecurityConfig        URL 인가 규칙 + 필터 체인 + CORS + 401 엔트리포인트
│  │  ├─ JwtTokenProvider      HS256 토큰 발급/검증
│  │  ├─ JwtAuthenticationFilter  Bearer 파싱 → SecurityContext 주입
│  │  └─ AuthPrincipal         인증 주체(memberId, email) — 컨트롤러가 주입받음
│  └─ error/                   에러 처리 (전역)
│     ├─ ApiException          status+code 를 들고 다니는 도메인 예외 베이스
│     ├─ Exceptions            DuplicateEmail / InvalidCredentials / NoTicketsAvailable / CandidateNotFound
│     ├─ ApiError              일관된 에러 응답 본문
│     └─ GlobalExceptionHandler  @RestControllerAdvice — 모든 예외를 HTTP로 매핑
│
├─ member/                     회원·인증
│  ├─ controller/AuthController     POST /api/v1/auth/signup|login
│  ├─ service/AuthService           가입(+무료티켓 지급)·로그인·토큰발급
│  ├─ domain/Member                 email UNIQUE, BCrypt 해시
│  ├─ repository/MemberRepository
│  └─ dto/ Signup/Login/AuthResponse
│
├─ ticket/                     투표권
│  ├─ controller/ TicketController(/me), DevTicketController(/dev/tickets)
│  ├─ service/TicketService         발급(데모용)·미사용 잔량
│  ├─ domain/ Ticket, TicketType(free|paid), TicketStatus(unused|used) + 컨버터
│  ├─ repository/TicketRepository   ★원자적 차감 쿼리 (아래 3.2)
│  └─ dto/ TicketBalance/GrantTicket
│
├─ candidate/                  후보 (20명)
│  ├─ controller/CandidateController  GET /api/v1/candidates (공개)
│  ├─ service/CandidateService
│  ├─ domain/Candidate
│  ├─ repository/CandidateRepository
│  └─ dto/CandidateResponse
│
└─ vote/                       투표·집계·순위 (시스템의 심장)
   ├─ controller/ VoteController(POST /votes), RankingController(GET /ranking)
   ├─ service/
   │  ├─ VoteService            ★멱등성 오케스트레이션 (트랜잭션 밖, 3.1)
   │  ├─ VoteWriter             ★트랜잭션 경계: 티켓차감+vote INSERT (all-or-nothing)
   │  ├─ AggregationService     ★비동기 집계 @Scheduled (3.3)
   │  └─ RankingService         순위 읽기 (의도된 읽기 병목)
   ├─ domain/ Vote(append-only), VoteCount(집계 캐시)
   ├─ repository/
   │  ├─ VoteRepository         findByIdempotencyKey
   │  ├─ VoteCountRepository
   │  ├─ VoteQueryRepository    QueryDSL — 원장 GROUP BY 집계
   │  ├─ RankingQueryRepository QueryDSL — vote_count⨝candidate 순위
   │  └─ projection/ CandidateTally, RankingRow
   └─ dto/ VoteRequest, VoteResponse, RankingResponse
```

DB 스키마는 Liquibase 가 소유: `src/main/resources/db/changelog/` (001 스키마 / 002 후보20 시드).

---

## 2. 요청 흐름 (3개만 알면 전체가 보인다)

### 2.1 회원가입 → 토큰
```
POST /auth/signup → AuthController → AuthService.signup
  ├─ existsByEmail (사전 차단) ─┐
  ├─ save(Member, BCrypt)      ├─ 둘 다: email UNIQUE 제약이 레이스 최종 방어
  ├─ TicketService.grantFreeTickets(10)   (데모 편의)
  └─ JwtTokenProvider.createAccessToken → AuthResponse(accessToken, 1h)
```

### 2.2 투표 (핵심 경로) — 삼중 안전망
```
POST /votes  {candidateId, idempotencyKey}   (Bearer 필요)
 → JwtAuthenticationFilter 가 memberId 를 SecurityContext 에 주입
 → VoteController → VoteService.vote(memberId, req)        [트랜잭션 밖]
     (1) findByIdempotencyKey → 있으면 즉시 DUPLICATE 반환  ← 멱등 빠른 경로(최적화)
     (2) candidate 존재 검증 → 없으면 404
     (3) VoteWriter.write(...)                              [트랜잭션 안]
            a. findClaimableTicketId  : 미사용 티켓 1장 잠그며 선점 (FOR UPDATE SKIP LOCKED)
            b. markUsed               : status='used' WHERE status='unused' → 영향행 1 확인
            c. saveAndFlush(Vote)     : append-only INSERT (여기서 유니크 충돌 결정적 발생)
     (3') catch DataIntegrityViolation: 동시 중복 레이스 → 기존 표 읽어 DUPLICATE 흡수
```

### 2.3 라이브 순위 (읽기)
```
[백그라운드] AggregationService.@Scheduled(2s)
   VoteQueryRepository.tallyByCandidate (GROUP BY) → vote_count 갱신(dirty checking)

[요청]     GET /ranking → RankingService → RankingQueryRepository
   vote_count ⨝ candidate ORDER BY count DESC   ← 캐시 없이 매번 RDB 직격 = 1단계 병목
```

---

## 3. 중요 알고리즘 (면접에서 물어볼 그 부분)

### 3.1 멱등성: insert-or-get (Spring 표준 패턴)
- **보증의 본체는 DB 유니크 제약** `uq_vote_idempotency`. 앱의 fast-path 조회는 *최적화*일 뿐.
- 동시에 같은 키로 들어온 진짜 레이스: 둘 다 fast-path 통과 → 둘 다 INSERT 시도 →
  Postgres 가 유니크 인덱스에 **행 잠금**을 걸어 한 건만 성공, 패자는 충돌.
- 패자는 에러가 아니라 **"이미 접수됨(DUPLICATE)"** 으로 흡수해야 멱등성이 성립
  → `VoteService` 의 단 하나뿐인 `catch(DataIntegrityViolationException)` 가 그 변환을 담당.
- 이 catch 가 `VoteWriter`(트랜잭션) **밖**에 있는 이유: 충돌 시 writer 트랜잭션이 **통째로 롤백**되어
  선점했던 티켓까지 풀린 뒤, 새 트랜잭션으로 승자의 결과를 읽어 돌려주기 위함.

### 3.2 원자적 티켓 차감 (이중사용 방어, RFC 5.2)
```sql
-- 1단계: 미사용 1장을 '잠그며' 집는다. 동시 투표자들은 SKIP LOCKED 로 서로 다른 티켓을 집어 경합 0
SELECT id FROM ticket WHERE user_id=? AND status='unused' ORDER BY id FOR UPDATE SKIP LOCKED LIMIT 1;
-- 2단계: 잠근 티켓을 소모. 영향행이 1인지 확인 (0이면 거부)
UPDATE ticket SET status='used' WHERE id=? AND status='unused';
```
- `FOR UPDATE SKIP LOCKED` 가 핵심: 인기 후보에 몰려도 **같은 행을 두고 줄 서지 않는다**(핫행 직렬화 회피).
- 같은 트랜잭션에서 vote INSERT 까지 묶여 **all-or-nothing**. `vote.ticket_id UNIQUE` 가 최종 봉인.

### 3.3 비동기 집계 (핫키 병목 원천 차단, RFC 5.3)
- 🚫 절대 안 하는 것: `UPDATE candidate SET count=count+1` → 인기 후보 단일 행 락 직렬화 = 고RPS 죽음.
- ✅ 대신: 표는 **INSERT만**(append-only), 카운트는 `@Scheduled` 가 주기적으로 `GROUP BY` 재계산해
  `vote_count` 에 적재. 읽기는 이 캐시만 본다. 쓰기 경합과 읽기 팬아웃을 **분리**.
- 트레이드오프: 순위는 **결과적 정합성**(최대 ~집계주기 지연). 투표/티켓은 **강한 정합성**. (RFC 3.2 그대로)

### 3.4 인증 (JWT access-token 단독)
- 무상태(stateless): 서버는 토큰 저장소를 두지 않는다. 리프레시 토큰/회전 없음 → 만료 시 재로그인.
- `JwtAuthenticationFilter` 가 매 요청 Bearer 를 파싱해 `AuthPrincipal(memberId)` 를 SecurityContext 에 넣고,
  컨트롤러는 `@AuthenticationPrincipal` 로 받는다. 검증 실패는 401(JSON), 무인가 접근도 401.

---

## 4. 정합성 장치 ↔ 코드 매핑 (RFC 삼중 안전망)

| 장치 | 코드 위치 | 막는 것 |
|---|---|---|
| 멱등성 키 UNIQUE | `001-schema.sql` uq_vote_idempotency + `VoteService` 흡수 | 동일 요청 중복 반영 |
| 원자적 티켓 차감 | `TicketRepository.findClaimableTicketId`+`markUsed` | 한 티켓 두 번 사용 |
| 티켓 UNIQUE | `001-schema.sql` uq_vote_ticket | 위 둘을 DB 레벨 재봉인 |
| 트랜잭션 경계 | `VoteWriter`(@Transactional) | 차감+INSERT 부분성공(유실) |

---

## 5. 의도된 단순함 — "일부러 뺀 것" (단순함은 버그가 아니라 전략)

1단계 목적은 *기능 완성도*가 아니라 **병목 실증**(RFC 5.5, 데이터 모델은 RFC 6 그대로). 그래서 뺀 것과 지킨 것을 명확히 구분한다.

| 생략 | 이유 |
|---|---|
| `user`/`member` 테이블, 인증 | RFC Non-Goals. `ticket.user_id`는 외부 식별자로만 취급 |
| `payment`/결제 상세 | RFC 5.2 "결제 채널 추상화 — 성공→티켓 발급으로 수렴". 1단계는 티켓이 이미 발급됐다고 가정 |
| 후보 메타(프로필/소속/이미지) | 집계·투표 경로와 무관. `name`만 |
| 카운터 동기 증가 컬럼 | RFC 5.3 **금지**: `UPDATE candidate SET count=count+1` 단일행 락 직렬화 → 핫키 병목. 그래서 append-only + 비동기 집계 |
| 파티셔닝·샤딩 카운터 | RFC 5.3 *옵션*. 2·3단계에서 측정 후 도입 |

> 단순한 건 **읽기 경로와 확장 장치**뿐. 정합성(투표·티켓 = 강한 정합성)은 타협하지 않는다 → 장치는 **§4**, 의도적으로 남긴 읽기 병목은 **§6**.

---

## 6. 1단계에서 "일부러 남긴" 병목 (이게 실험의 목적)
- 라이브 순위 읽기에 **캐시 없음** → 폴링 부하가 그대로 RDB로 → HikariCP 풀(기본 20) 포화 관측.
- 집계가 매 주기 **전체 GROUP BY** → 표가 쌓일수록 비용 증가.
- 이 수치(p99, 풀 사용률, 실패율)를 k6 로 측정 → 2단계(Redis 캐시) 도입 근거. (RFC 9 부록 서사)
- 기록 서사: **증상 → 측정 → 진단 → 처방 → 재측정** (RFC 9 부록/블로그).
