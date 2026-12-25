--liquibase formatted sql

--changeset peakda:20261209-005-add-festivals-theme-and-date-confirmed
ALTER TABLE festivals ADD COLUMN theme TEXT;
ALTER TABLE festivals ADD COLUMN bloom_category TEXT;
ALTER TABLE festivals ADD COLUMN is_date_confirmed BOOLEAN NOT NULL DEFAULT TRUE;
UPDATE festivals SET theme = kind WHERE kind IN ('TREE', 'SUNRISE');
CREATE INDEX idx_festivals_theme_starts_on ON festivals (theme, starts_on) WHERE theme IS NOT NULL;
COMMENT ON COLUMN festivals.theme IS '탐색 노출 묶음(FLOWER, TREE, SUNRISE, LIGHT, SNOW, ICE). 없으면 탐색에 나오지 않는다';
COMMENT ON COLUMN festivals.bloom_category IS 'theme 이 FLOWER 일 때 이름에서 찾은 꽃 종류';
COMMENT ON COLUMN festivals.is_date_confirmed IS '관리자가 날짜를 확정하지 않은 행사면 false';
--rollback DROP INDEX idx_festivals_theme_starts_on; ALTER TABLE festivals DROP COLUMN is_date_confirmed; ALTER TABLE festivals DROP COLUMN bloom_category; ALTER TABLE festivals DROP COLUMN theme;
