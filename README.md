# Live Tally — 실시간 투표 시스템 (Phase 1: RDBMS-only)

> [voting-system-rfc.md](docs/voting-system-rfc.md) 의 **5.5 단계적 도입 1단계**를 구현한다.
> 의도적으로 **단순한 RDBMS-only** 버전 — 부하 테스트로 읽기 병목을 *실증*하기 위함. (Redis·Kafka·SSE는 2·3단계)

---

## 스택

| 영역 | 선택 | 비고 |
|---|---|---|
| 언어/런타임 | **Java 21 (LTS)**, **Spring Boot 3.5** | 검증된 LTS급. (Java25+Boot4는 호환 거칠어 보류) |
| 빌드 | Gradle (Groovy DSL) | wrapper 8.10.2 |
| 영속성 | Spring Data JPA + **QueryDSL (OpenFeign 포크 6.11)** | 공식 QueryDSL은 EOL(방치·CVE) → 유지보수되는 `io.github.openfeign.querydsl`. 패키지명 동일(`com.querydsl.*`) |
| 인증 | **JWT (Spring Security)** | 회원가입·로그인. **단기 액세스 토큰 단독 — refresh 토큰 없음** |
| DB | **PostgreSQL 18** | 최신 stable 메이저. source of truth |
| 마이그레이션 | **Liquibase** | 스키마를 코드로 버전 관리 (단계별 변경 이력) |
| 컨테이너 | Docker / docker-compose | app + postgres (+ prometheus·grafana 선택) |
| 모니터링 | Actuator + Micrometer + Prometheus + Grafana | 병목을 *숫자로* — 커넥션풀 포화, p99 |
| 부하 테스트 | **k6** | 쓰기/읽기 시나리오 |
| 테스트 | JUnit5 + **Testcontainers** | 동시성(멱등성·이중사용) 정확성 검증 |
| API 문서 | springdoc-openapi (Swagger UI) | 수동 검증 |
| 보일러플레이트 | Lombok | |

> **2·3단계로 미룬 것 (RFC 5.5 지시):** Redis(멱등성 SETNX·집계 캐시·Pub/Sub), Kafka(접수 버퍼), SSE(읽기 푸시).

---

## ERD

```mermaid
erDiagram
    MEMBER    ||--o{ TICKET : "보유"
    CANDIDATE ||--o{ VOTE : "받는다"
    CANDIDATE ||--|| VOTE_COUNT : "집계된다"
    TICKET    ||--o| VOTE : "소모되어 1표"

    MEMBER {
        bigint      id PK "회원 식별자"
        varchar     email "UNIQUE — 로그인 ID"
        varchar     password_hash "BCrypt 해시 (평문 저장 금지)"
        varchar     nickname "표시 이름"
        timestamptz created_at "가입 시각"
    }

    CANDIDATE {
        bigint      id PK "후보 식별자"
        varchar     name "후보(연습생) 이름"
        int         display_order "노출 정렬 순서"
        timestamptz created_at "생성 시각"
    }

    TICKET {
        bigint      id PK "티켓 식별자"
        bigint      user_id FK "MEMBER.id — 소유자"
        varchar     type "free | paid (무료/유료)"
        varchar     status "unused | used — 원자적 차감 대상"
        timestamptz issued_at "발급 시각"
        timestamptz expires_at "만료 시각 (nullable)"
    }

    VOTE {
        bigint      id PK "표 식별자"
        bigint      ticket_id FK "UNIQUE — 소모한 티켓, 이중사용 방어(5.2)"
        bigint      candidate_id FK "득표한 후보"
        uuid        idempotency_key "UNIQUE — 클라 생성 UUID, 멱등성(5.1)"
        timestamptz created_at "접수 시각 (append-only)"
    }

    VOTE_COUNT {
        bigint      candidate_id PK "FK CANDIDATE.id"
        bigint      count "비동기 집계 결과 (캐시)"
        timestamptz updated_at "마지막 집계 시각"
    }
```

### 관계 요약
- `ticket.user_id` → `member.id` : **N:1** (회원 1명이 여러 티켓 보유. FK)
- `vote.ticket_id` → `ticket.id` : **1:1** (티켓 1장은 정확히 1표로만 소모. UNIQUE 제약)
- `vote.candidate_id` → `candidate.id` : **N:1** (후보 1명이 다수 표)
- `vote_count.candidate_id` → `candidate.id` : **1:1** (후보당 집계 행 1개)

### 컬럼 사전 (Data Dictionary)
| 테이블 | 컬럼 | 타입 | 제약/설명 |
|---|---|---|---|
| **member** | id | bigint | PK, identity |
| | email | varchar(255) | **UNIQUE**, 로그인 ID |
| | password_hash | varchar(100) | BCrypt 해시 |
| | nickname | varchar(50) | 표시 이름 |
| | created_at | timestamptz | 기본값 now() |
| **candidate** | id | bigint | PK, identity |
| | name | varchar(100) | 후보 이름 |
| | display_order | int | 정렬 순서 |
| | created_at | timestamptz | 기본값 now() |
| **ticket** | id | bigint | PK, identity |
| | user_id | bigint | **FK→member.id**, 인덱스 |
| | type | varchar(10) | CHECK `free\|paid` |
| | status | varchar(10) | CHECK `unused\|used`, 기본 unused. 부분 인덱스(unused) |
| | issued_at | timestamptz | 기본값 now() |
| | expires_at | timestamptz | nullable |
| **vote** | id | bigint | PK, identity |
| | ticket_id | bigint | **FK→ticket.id**, **UNIQUE**(이중사용) |
| | candidate_id | bigint | **FK→candidate.id**, 인덱스(집계용) |
| | idempotency_key | uuid | **UNIQUE**(멱등성) |
| | created_at | timestamptz | append-only, 기본값 now() |
| **vote_count** | candidate_id | bigint | **PK, FK→candidate.id** |
| | count | bigint | 집계값, 기본 0 |
| | updated_at | timestamptz | 마지막 집계 시각 |

---

## "이렇게 단순해도 되나?" — 의도된 단순함의 근거

RFC **6번 데이터 모델을 그대로** 쓰라는 지시가 있고, 1단계의 목적은 *기능 완성도*가 아니라 **병목 실증**이다. 그래서 의도적으로 뺀 것과, 그럼에도 최소한으로 지킨 것을 구분한다.

### 일부러 뺀 것 (단순함은 버그가 아니라 전략)
| 생략 | 이유 |
|---|---|
| `user`/`member` 테이블, 인증 | RFC Non-Goals. `ticket.user_id`는 외부 식별자로만 취급 |
| `payment`/결제 상세 | RFC 5.2 "결제 채널 추상화 — 성공→티켓 발급으로 수렴". 1단계는 티켓이 이미 발급됐다고 가정 |
| 후보 메타(프로필/소속/이미지) | 집계·투표 경로와 무관. `name`만 |
| 카운터 동기 증가 컬럼 | RFC 5.3 **금지**: `UPDATE candidate SET count=count+1` 단일행 락 직렬화 → 핫키 병목. 그래서 append-only + 비동기 집계 |
| 파티셔닝·샤딩 카운터 | RFC 5.3 *옵션*. 2·3단계에서 측정 후 도입 |

### 그래도 반드시 지킨 정합성 장치 (RFC "삼중 안전망" 5.2)
1. **멱등성 키** `vote.idempotency_key UNIQUE` — 중복 요청 1회만 반영 (5.1)
2. **원자적 티켓 차감** `UPDATE ticket SET status='used' WHERE id=? AND status='unused'` → 영향행 1 검증 (0이면 거부)
3. **티켓 유니크** `vote.ticket_id UNIQUE` — 위 둘을 DB 레벨에서 한 번 더 봉인

> 즉 "단순"하지만 **정합성은 타협 안 함**(NFR: 투표·티켓 = 강한 정합성). 단순한 건 *읽기 경로와 확장 장치*뿐.

### 1단계에서 일부러 남겨둔 병목 (이게 핵심)
- **읽기(라이브 순위)는 캐시 없이 RDB를 직접 조회** → 폴링 부하가 그대로 DB로 → 부하 테스트에서 커넥션풀 포화/지연 폭증을 **측정**한다.
- 측정값 → 2단계(Redis 캐시) 도입 근거. 이 "증상→측정→진단→처방→재측정" 기록이 9번 부록(블로그)의 서사.

---

## 투표 흐름

> 클라는 **티켓 ID를 보내지 않는다.** 서버가 사용자의 미사용 티켓 1장을 원자적으로 선점한다.
> `POST /api/v1/votes  { candidateId, idempotencyKey }`  (Bearer 토큰 필요)

```mermaid
sequenceDiagram
    autonumber
    actor C as Client
    participant API as VoteController
    participant S as VoteService (Tx 밖)
    participant W as VoteWriter (@Transactional)
    participant DB as PostgreSQL
    participant AGG as Aggregator (@Scheduled)

    C->>API: POST /votes {candidateId, idempotencyKey}
    API->>S: vote(memberId, req)
    S->>DB: findByIdempotencyKey(key)
    alt 이미 존재 (재시도)
        DB-->>S: vote
        S-->>C: 200 DUPLICATE (재처리 X)
    else 신규
        S->>DB: candidate 존재? (없으면 404)
        S->>W: write(memberId, candidateId, key)
        W->>DB: SELECT ... FOR UPDATE SKIP LOCKED (미사용 티켓 선점)
        alt 미사용 티켓 없음
            W-->>S: NoTicketsAvailable
            S-->>C: 409 NO_TICKETS
        else 선점 성공
            W->>DB: UPDATE ticket SET used WHERE unused (영향행=1 확인)
            W->>DB: INSERT vote (saveAndFlush)
            alt 동시 중복 레이스 → uq_idempotency 충돌
                DB-->>W: DataIntegrityViolation
                W-->>S: 예외 (Tx 롤백 → 선점 티켓도 해제)
                S->>DB: findByIdempotencyKey(key) (승자 재조회)
                S-->>C: 200 DUPLICATE
            else 정상
                DB-->>W: vote 저장
                W-->>S: vote
                S-->>C: 201 CREATED
            end
        end
    end

    Note over AGG,DB: 백그라운드(주기 ~2s)
    AGG->>DB: GROUP BY 집계 → vote_count 갱신
    C->>API: GET /ranking
    API->>DB: vote_count ⨝ candidate (캐시 없음 = 의도된 읽기 병목)
    API-->>C: 순위 (결과적 정합성)
```

**삼중 안전망**: ① `idempotency_key UNIQUE`(멱등) ② 원자적 차감 `FOR UPDATE SKIP LOCKED` + 영향행1 ③ `ticket_id UNIQUE`(이중사용). 자세한 알고리즘은 [docs/architecture.md](docs/architecture.md) §3.

---

## 상태 / 다음 단계
- [x] 스택 확정, ERD/스키마 검토
- [x] 프로젝트 스캐폴딩 + Liquibase changelog (5테이블 + 후보 20 시드 + DB 코멘트)
- [x] 엔티티/리포지토리/서비스/컨트롤러 (인증·투표·집계·순위) — 컴파일/패키징 검증 완료
- [x] 코드 검수(백엔드 5축) + 인계 문서 [docs/architecture.md](docs/architecture.md)
- [ ] 핵심 로직 테스트 (멱등성·원자차감·동시성, Testcontainers)
- [ ] CI/CD (GitHub Actions → OCI)
- [ ] 프론트 (회원가입→투표→순위)
- [ ] Docker compose 실행·스모크 검증
- [ ] 부하 테스트 → 읽기 병목 측정 (부록 9 기록)
