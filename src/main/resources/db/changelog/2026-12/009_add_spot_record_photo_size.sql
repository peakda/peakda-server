--liquibase formatted sql

--changeset peakda:20261219-009-add-spot-record-photo-size
ALTER TABLE spot_record_photo_uploads ADD COLUMN width INTEGER;
ALTER TABLE spot_record_photo_uploads ADD COLUMN height INTEGER;
ALTER TABLE spot_record_photos ADD COLUMN width INTEGER;
ALTER TABLE spot_record_photos ADD COLUMN height INTEGER;
COMMENT ON COLUMN spot_record_photo_uploads.width IS 'main variant 가로(px). 크기 기록 전 업로드는 NULL';
COMMENT ON COLUMN spot_record_photo_uploads.height IS 'main variant 세로(px). 크기 기록 전 업로드는 NULL';
COMMENT ON COLUMN spot_record_photos.width IS 'main variant 가로(px). 백필 전 사진은 NULL';
COMMENT ON COLUMN spot_record_photos.height IS 'main variant 세로(px). 백필 전 사진은 NULL';
--rollback ALTER TABLE spot_record_photos DROP COLUMN height;
--rollback ALTER TABLE spot_record_photos DROP COLUMN width;
--rollback ALTER TABLE spot_record_photo_uploads DROP COLUMN height;
--rollback ALTER TABLE spot_record_photo_uploads DROP COLUMN width;
