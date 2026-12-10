--liquibase formatted sql

--changeset peakda:20261210-007-create-card-news
CREATE TABLE card_news (
    id BIGSERIAL PRIMARY KEY,
    type TEXT NOT NULL,
    status TEXT NOT NULL,
    title TEXT NOT NULL,
    caption TEXT NOT NULL,
    cover_image_key TEXT NOT NULL,
    source_url TEXT,
    season TEXT NOT NULL,
    exposure_starts_on DATE NOT NULL,
    exposure_ends_on DATE NOT NULL,
    representative BOOLEAN NOT NULL DEFAULT FALSE,
    keep_in_archive BOOLEAN NOT NULL DEFAULT FALSE,
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_card_news_exposure_period CHECK (exposure_starts_on <= exposure_ends_on)
);
CREATE INDEX idx_card_news_status_type_exposure ON card_news (status, type, exposure_ends_on);
COMMENT ON TABLE card_news IS '탐색 카드뉴스(인스타 게시물: 명소 추천, 계절 이야기)';
COMMENT ON COLUMN card_news.type IS 'SPOT_RECOMMENDATION, SEASON_STORY';
COMMENT ON COLUMN card_news.status IS 'DRAFT, PUBLISHED. 발행한 글만 사용자 API에 나온다';
COMMENT ON COLUMN card_news.cover_image_key IS '표지 이미지 오브젝트 키(4:5)';
COMMENT ON COLUMN card_news.source_url IS '인스타 원문 링크';
COMMENT ON COLUMN card_news.season IS '계절 도감과 같은 SPRING, SUMMER, AUTUMN, WINTER';
COMMENT ON COLUMN card_news.exposure_starts_on IS '노출 시작일(KST, 포함)';
COMMENT ON COLUMN card_news.exposure_ends_on IS '노출 종료일(KST, 포함)';
COMMENT ON COLUMN card_news.representative IS '이번 주 가볼 곳 대표 여부';
COMMENT ON COLUMN card_news.keep_in_archive IS '노출 기간이 지나도 계절 이야기 모음에 남길지';

CREATE TABLE card_news_slides (
    id BIGSERIAL PRIMARY KEY,
    card_news_id BIGINT NOT NULL REFERENCES card_news (id),
    sort_order INT NOT NULL,
    image_key TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_card_news_slides_order UNIQUE (card_news_id, sort_order)
);
COMMENT ON TABLE card_news_slides IS '카드뉴스 슬라이드 이미지(4:5)';

CREATE TABLE card_news_spots (
    id BIGSERIAL PRIMARY KEY,
    card_news_id BIGINT NOT NULL REFERENCES card_news (id),
    chip_order INT NOT NULL,
    spot_id BIGINT NOT NULL,
    source_note TEXT,
    checked_on DATE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_card_news_spots_order UNIQUE (card_news_id, chip_order),
    CONSTRAINT uk_card_news_spots_spot UNIQUE (card_news_id, spot_id)
);
COMMENT ON TABLE card_news_spots IS '카드뉴스 연결 명소';
COMMENT ON COLUMN card_news_spots.source_note IS '점등 시간, 운영 기간 등의 출처 문구';
COMMENT ON COLUMN card_news_spots.checked_on IS '출처를 확인한 날짜';

CREATE TABLE card_news_partner_links (
    id BIGSERIAL PRIMARY KEY,
    card_news_id BIGINT NOT NULL REFERENCES card_news (id),
    sort_order INT NOT NULL,
    name TEXT NOT NULL,
    button_text TEXT NOT NULL,
    url TEXT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_card_news_partner_links_card_news_id ON card_news_partner_links (card_news_id);
COMMENT ON TABLE card_news_partner_links IS '카드뉴스 제휴 링크(글마다 최대 2개). /go/{id} 로 이동한다';

CREATE TABLE partner_link_clicks (
    id BIGSERIAL PRIMARY KEY,
    link_id BIGINT NOT NULL,
    card_news_id BIGINT NOT NULL,
    device_id TEXT NOT NULL,
    clicked_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_partner_link_clicks_link_clicked_at ON partner_link_clicks (link_id, clicked_at);
COMMENT ON TABLE partner_link_clicks IS '제휴 링크 클릭 기록. 링크가 지워져도 남기려고 FK를 두지 않는다';
COMMENT ON COLUMN partner_link_clicks.device_id IS '익명 기기 ID(device-id 쿠키). 회원 ID는 남기지 않는다';
--rollback DROP TABLE partner_link_clicks; DROP TABLE card_news_partner_links; DROP TABLE card_news_spots; DROP TABLE card_news_slides; DROP TABLE card_news;
