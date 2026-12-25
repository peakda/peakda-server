--liquibase formatted sql

--changeset peakda:20261219-011-add-spot-record-link-type-and-affiliate
ALTER TABLE spot_records
    ADD COLUMN content_link_type       TEXT,
    ADD COLUMN affiliate_link_url      TEXT,
    ADD COLUMN affiliate_link_platform TEXT,
    ADD COLUMN affiliate_product_name  TEXT;
UPDATE spot_records SET content_link_type = 'GENERAL' WHERE content_link_url IS NOT NULL;
-- 배포가 이전 이미지로 되돌아가도(컬럼을 모르는 코드) 링크 저장이 실패하지 않도록 기본값을 두고 한 방향만 검사한다.
ALTER TABLE spot_records ALTER COLUMN content_link_type SET DEFAULT 'GENERAL';
ALTER TABLE spot_records
    ADD CONSTRAINT ck_spot_records_content_link_type CHECK (
        content_link_type IS NULL OR content_link_type IN ('GENERAL', 'AD', 'SPONSORED')
    ),
    ADD CONSTRAINT ck_spot_records_content_link_type_required CHECK (
        content_link_url IS NULL OR content_link_type IS NOT NULL
    ),
    ADD CONSTRAINT ck_spot_records_affiliate_link_platform CHECK (
        affiliate_link_platform IS NULL OR affiliate_link_platform IN ('COUPANG', 'NAVER_SHOPPING', 'UNSUPPORTED')
    ),
    ADD CONSTRAINT ck_spot_records_affiliate_link_set CHECK (
        (affiliate_link_url IS NULL) = (affiliate_link_platform IS NULL)
            AND (affiliate_link_url IS NULL) = (affiliate_product_name IS NULL)
    );
COMMENT ON COLUMN spot_records.content_link_type IS '관련 콘텐츠 링크의 광고·협찬 표시(GENERAL/AD/SPONSORED). 링크가 없으면 NULL';
COMMENT ON COLUMN spot_records.affiliate_link_url IS '제휴 상품 링크. 기록 1건당 1개, 없으면 NULL';
COMMENT ON COLUMN spot_records.affiliate_link_platform IS 'affiliate_link_url hostname 으로 서버가 분류한 판매처. 목록에 없는 도메인은 UNSUPPORTED';
COMMENT ON COLUMN spot_records.affiliate_product_name IS '제휴 상품명. 제휴 상품 링크가 있으면 필수';
--rollback ALTER TABLE spot_records DROP CONSTRAINT ck_spot_records_affiliate_link_set, DROP CONSTRAINT ck_spot_records_affiliate_link_platform, DROP CONSTRAINT ck_spot_records_content_link_type_required, DROP CONSTRAINT ck_spot_records_content_link_type, DROP COLUMN affiliate_product_name, DROP COLUMN affiliate_link_platform, DROP COLUMN affiliate_link_url, DROP COLUMN content_link_type;
