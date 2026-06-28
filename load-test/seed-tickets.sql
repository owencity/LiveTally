-- 대량 티켓 시드 (부하 테스트용). dev 엔드포인트보다 빠르게 수백만 장을 꽂는다.
-- 사용법:
--   docker exec -i livetally-postgres psql -U livetally -d livetally \
--     -v uid=1 -v n=2000000 -f - < load-test/seed-tickets.sql
-- (uid = 대상 member.id, n = 발급할 무료 티켓 수)

INSERT INTO ticket (user_id, type, status)
SELECT :uid, 'free', 'unused'
FROM generate_series(1, :n);
