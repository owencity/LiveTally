--liquibase formatted sql

--changeset live-tally:100-seed-candidates
INSERT INTO candidate (name, display_order) VALUES
('강하준', 1),  ('서지호', 2),  ('윤도영', 3),  ('한태경', 4),  ('차은우', 5),
('백승현', 6),  ('오시온', 7),  ('류재민', 8),  ('정해성', 9),  ('남기현', 10),
('문지후', 11), ('고우진', 12), ('임세준', 13), ('박찬열', 14), ('신유담', 15),
('조이안', 16), ('황리오', 17), ('권다온', 18), ('배현우', 19), ('석준영', 20);
--rollback DELETE FROM candidate;

--changeset live-tally:101-init-vote-count
INSERT INTO vote_count (candidate_id, count)
SELECT id, 0 FROM candidate;
--rollback DELETE FROM vote_count;
