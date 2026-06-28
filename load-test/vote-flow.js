// 쓰기 경로 부하: 회원가입 → 티켓 지급 → 투표(멱등성 키마다 UUID). (RFC 5.1 / 5.2)
// 각 VU 가 자기 계정을 만들고 티켓을 받은 뒤 무작위 후보에 투표한다.
// 마감 직전 피크(~4,600 RPS)를 흉내내려면 stages 를 올린다.
//
// 실행: k6 run -e TICKETS_PER_VU=300 load-test/vote-flow.js
import http from 'k6/http';
import { check } from 'k6';
import { uuidv4 } from 'https://jslib.k6.io/k6-utils/1.4.0/index.js';

const BASE = __ENV.BASE_URL || 'http://localhost:8080';
const TICKETS_PER_VU = Number(__ENV.TICKETS_PER_VU || 300);
const JSON_HEADERS = { 'Content-Type': 'application/json' };

export const options = {
  scenarios: {
    vote_writes: {
      executor: 'ramping-vus',
      startVUs: 10,
      stages: [
        { target: 100, duration: '30s' },
        { target: 300, duration: '1m' },
        { target: 300, duration: '30s' },
      ],
    },
  },
  thresholds: {
    http_req_duration: ['p(99)<1000'],
    checks: ['rate>0.99'],
  },
};

// VU-스코프 상태 (default 함수 첫 실행 때 1회 준비)
let token = null;
let candidateIds = [];

function prepareVU() {
  const email = `load_${__VU}_${Date.now()}@test.local`;
  const password = 'password123';

  let res = http.post(`${BASE}/api/v1/auth/signup`,
    JSON.stringify({ email, password, nickname: `vu${__VU}` }), { headers: JSON_HEADERS });
  if (res.status !== 201 && res.status !== 409) return false;

  res = http.post(`${BASE}/api/v1/auth/login`,
    JSON.stringify({ email, password }), { headers: JSON_HEADERS });
  if (res.status !== 200) return false;
  token = res.json('accessToken');

  const auth = { headers: { ...JSON_HEADERS, Authorization: `Bearer ${token}` } };
  http.post(`${BASE}/api/v1/dev/tickets?count=${TICKETS_PER_VU}`, null, auth);

  res = http.get(`${BASE}/api/v1/candidates`);
  candidateIds = res.json().map((c) => c.id);
  return candidateIds.length > 0;
}

export default function () {
  if (!token && !prepareVU()) return;

  const candidateId = candidateIds[Math.floor(Math.random() * candidateIds.length)];
  const body = JSON.stringify({ candidateId, idempotencyKey: uuidv4() });
  const res = http.post(`${BASE}/api/v1/votes`, body, {
    headers: { ...JSON_HEADERS, Authorization: `Bearer ${token}` },
  });
  // 201=신규, 200=멱등중복, 409=티켓소진(정상 한도)
  check(res, { 'vote accepted': (r) => r.status === 201 || r.status === 200 || r.status === 409 });
}
