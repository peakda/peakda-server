--liquibase formatted sql

--changeset peakda:20261225-017-add-festival-landmark-spot
ALTER TABLE festival_landmarks ADD COLUMN spot_id BIGINT;
COMMENT ON COLUMN festival_landmarks.spot_id IS '찜과 기록에 쓰는 스팟 id. 관리자가 연결하기 전이면 null';
--rollback ALTER TABLE festival_landmarks DROP COLUMN spot_id;
