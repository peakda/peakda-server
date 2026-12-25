--liquibase formatted sql

--changeset peakda:20261209-006-create-festival-series
CREATE TABLE festival_series (
    id BIGSERIAL PRIMARY KEY,
    series_key TEXT NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
COMMENT ON TABLE festival_series IS '같은 축제의 연도별 회차 묶음';
COMMENT ON COLUMN festival_series.series_key IS '시·도와 회차·연도를 뺀 축제 이름으로 만든 묶음 키';
ALTER TABLE festivals ADD COLUMN series_id BIGINT REFERENCES festival_series (id);
CREATE INDEX idx_festivals_series_id ON festivals (series_id);
COMMENT ON COLUMN festivals.series_id IS '같은 축제의 연도별 회차를 묶는 festival_series id';
--rollback DROP INDEX idx_festivals_series_id; ALTER TABLE festivals DROP COLUMN series_id; DROP TABLE festival_series;
