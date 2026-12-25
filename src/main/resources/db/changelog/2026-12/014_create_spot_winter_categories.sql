--liquibase formatted sql

--changeset peakda:20261225-014-create-spot-winter-categories
CREATE TABLE spot_winter_categories (
    id         BIGSERIAL PRIMARY KEY,
    spot_id    BIGINT      NOT NULL,
    category   TEXT        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_spot_winter_categories_spot_category UNIQUE (spot_id, category),
    CONSTRAINT ck_spot_winter_categories_category CHECK (category IN ('TREE', 'SNOW', 'SUNRISE', 'WINTER'))
);
CREATE INDEX ix_spot_winter_categories_category_spot ON spot_winter_categories (category, spot_id);
COMMENT ON TABLE spot_winter_categories IS '겨울 명소 구분. 한 스팟에 여러 개를 지정할 수 있고 하나라도 있으면 겨울 명소다';
COMMENT ON COLUMN spot_winter_categories.spot_id IS '스팟 id';
COMMENT ON COLUMN spot_winter_categories.category IS '구분 (TREE 트리, SNOW 눈, SUNRISE 일출, WINTER 그 밖의 겨울 명소)';
--rollback DROP TABLE spot_winter_categories;
