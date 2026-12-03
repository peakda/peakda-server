--liquibase formatted sql

--changeset peakda:20261203-003-add-spots-hidden-by-admin
ALTER TABLE spots ADD COLUMN hidden_by_admin BOOLEAN NOT NULL DEFAULT FALSE;
COMMENT ON COLUMN spots.hidden_by_admin IS '관리자가 숨긴 스팟. true면 visible 동기화가 다시 공개하지 않는다';
--rollback ALTER TABLE spots DROP COLUMN hidden_by_admin;
