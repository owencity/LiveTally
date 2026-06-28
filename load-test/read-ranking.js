// 1단계 헤드라인: 라이브 순위 읽기 폭주 → RDB 직접 조회 병목 실증 (RFC 5.4 / 5.5)
// 캐시가 없어 매 요청이 vote_count 를 RDB에서 읽는다. arrival rate 를 올리면
// HikariCP 풀(기본 20) 포화 → p99 급등 → 실패율 상승 이 관측되어야 한다.
//
// 실행: k6 run load-test/read-ranking.js   (또는)
//       docker run --rm -i --network host -e BASE_URL=http://localhost:8080 grafana/k6 run - < load-test/read-ranking.js
import http from 'k6/http';
import { check } from 'k6';

const BASE = __ENV.BASE_URL || 'http://localhost:8080';

export const options = {
  scenarios: {
    read_flood: {
      executor: 'ramping-arrival-rate',
      startRate: 200,
      timeUnit: '1s',
      preAllocatedVUs: 300,
      maxVUs: 3000,
      stages: [
        { target: 1000, duration: '30s' },
        { target: 5000, duration: '1m' },
        { target: 10000, duration: '1m' },
      ],
    },
  },
  thresholds: {
    // 일부러 빡센 목표 — 1단계에서 깨지는 걸 보는 게 목적
    http_req_duration: ['p(99)<1000'],
    http_req_failed: ['rate<0.01'],
  },
};

export default function () {
  const res = http.get(`${BASE}/api/v1/ranking`);
  check(res, { 'status is 200': (r) => r.status === 200 });
}
