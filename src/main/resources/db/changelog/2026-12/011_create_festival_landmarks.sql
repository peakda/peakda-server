--liquibase formatted sql

--changeset peakda:20261219-011-create-festival-landmarks
CREATE TABLE festival_landmarks (
    id BIGSERIAL PRIMARY KEY,
    festival_id BIGINT NOT NULL REFERENCES festivals (id) ON DELETE CASCADE,
    region_label TEXT,
    tour_api_content_id TEXT,
    place_type TEXT,
    store_type TEXT,
    end_date_status TEXT,
    lighting_status TEXT,
    lights_on_at TIME,
    lights_off_at TIME,
    lighting_note TEXT,
    pre_dawn_entry TEXT,
    closed_weekdays TEXT,
    closed_days_note TEXT,
    free_admission BOOLEAN NOT NULL DEFAULT FALSE,
    usage_conditions TEXT,
    parking_name TEXT,
    parking_address TEXT,
    parking_fee TEXT,
    parking_note TEXT,
    photo_credit TEXT,
    last_verified_on DATE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_festival_landmarks_festival UNIQUE (festival_id)
);
COMMENT ON TABLE festival_landmarks IS '트리·일출 명소(festivals.kind TREE·SUNRISE)의 관리자 입력 상세. 문구 값과 공개 상태는 festival_editorials 를 쓴다';
COMMENT ON COLUMN festival_landmarks.region_label IS '상세 제목 아래 지역 표시(예: 제주 서귀포시)';
COMMENT ON COLUMN festival_landmarks.tour_api_content_id IS '정보를 불러온 TourAPI contentid';
COMMENT ON COLUMN festival_landmarks.place_type IS '트리 장소 유형. OUTDOOR, COMMERCIAL, STORE';
COMMENT ON COLUMN festival_landmarks.store_type IS 'place_type 이 STORE 일 때 유형 뱃지. CAFE, RESTAURANT, SHOP';
COMMENT ON COLUMN festival_landmarks.end_date_status IS '트리 전시 종료일 상태. CONFIRMED, ESTIMATED, UNDECIDED';
COMMENT ON COLUMN festival_landmarks.lighting_status IS '트리 점등 상태. CONFIRMED(시각 확인), UNCONFIRMED, ALWAYS(운영 시간 내내)';
COMMENT ON COLUMN festival_landmarks.lighting_note IS '점등 요일 예외 문구(예: 금·토 23:00까지)';
COMMENT ON COLUMN festival_landmarks.pre_dawn_entry IS '일출 명소의 해 뜨기 전 입장. ALLOWED, NOT_ALLOWED, UNKNOWN';
COMMENT ON COLUMN festival_landmarks.closed_weekdays IS '매장 쉬는 요일(쉼표로 구분한 MONDAY~SUNDAY). 오늘 휴무 표시에 쓴다';
COMMENT ON COLUMN festival_landmarks.closed_days_note IS '정기 휴무 문구';
COMMENT ON COLUMN festival_landmarks.usage_conditions IS '쉼표로 구분한 이용 조건. ORDER_REQUIRED, FREE_VIEWING, VISIBLE_OUTSIDE';
COMMENT ON COLUMN festival_landmarks.parking_fee IS '주차 요금. FREE, PAID, UNKNOWN';
COMMENT ON COLUMN festival_landmarks.last_verified_on IS '출처 확인일 중 가장 최근 날짜. 30일이 지나면 재확인 대상';

CREATE TABLE festival_landmark_photos (
    id BIGSERIAL PRIMARY KEY,
    festival_id BIGINT NOT NULL REFERENCES festivals (id) ON DELETE CASCADE,
    sort_order INT NOT NULL,
    image_key TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_festival_landmark_photos_order UNIQUE (festival_id, sort_order)
);
COMMENT ON TABLE festival_landmark_photos IS '트리·일출 명소 대표 사진. 첫 장을 에디토리얼 히어로 이미지로도 쓴다';

CREATE TABLE festival_landmark_checks (
    id BIGSERIAL PRIMARY KEY,
    festival_id BIGINT NOT NULL REFERENCES festivals (id) ON DELETE CASCADE,
    sort_order INT NOT NULL,
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_festival_landmark_checks_order UNIQUE (festival_id, sort_order)
);
COMMENT ON TABLE festival_landmark_checks IS '트리·일출 명소의 방문 전 확인 항목';

CREATE TABLE festival_landmark_date_rules (
    id BIGSERIAL PRIMARY KEY,
    festival_id BIGINT NOT NULL REFERENCES festivals (id) ON DELETE CASCADE,
    sort_order INT NOT NULL,
    starts_on DATE NOT NULL,
    ends_on DATE NOT NULL,
    rule_type TEXT NOT NULL,
    content TEXT NOT NULL,
    alternative TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_festival_landmark_date_rules_order UNIQUE (festival_id, sort_order),
    CONSTRAINT ck_festival_landmark_date_rules_period CHECK (starts_on <= ends_on)
);
COMMENT ON TABLE festival_landmark_date_rules IS '특정 날짜·기간에만 운영이 달라지는 날짜 예외';
COMMENT ON COLUMN festival_landmark_date_rules.rule_type IS 'ENTRY_RESTRICTED, RESERVATION_REQUIRED, CLOSED, HOURS_CHANGED, CROWDED, FREE_ADMISSION. 선언 순서가 같은 날 겹칠 때의 노출 우선순위';
COMMENT ON COLUMN festival_landmark_date_rules.alternative IS '대신 볼 곳·방법';

CREATE TABLE festival_landmark_sources (
    id BIGSERIAL PRIMARY KEY,
    festival_id BIGINT NOT NULL REFERENCES festivals (id) ON DELETE CASCADE,
    sort_order INT NOT NULL,
    name TEXT NOT NULL,
    url TEXT NOT NULL,
    source_type TEXT NOT NULL,
    verified_on DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_festival_landmark_sources_order UNIQUE (festival_id, sort_order)
);
COMMENT ON TABLE festival_landmark_sources IS '직접 입력한 값의 출처. 공개하려면 1개 이상 필요하다';
COMMENT ON COLUMN festival_landmark_sources.source_type IS 'OFFICIAL, FACILITY, EVENT, STORE, ARTICLE. 상세 화면 줄 제목으로 쓴다';

CREATE TABLE festival_landmark_events (
    id BIGSERIAL PRIMARY KEY,
    festival_id BIGINT NOT NULL REFERENCES festivals (id) ON DELETE CASCADE,
    sort_order INT NOT NULL,
    event_festival_id BIGINT NOT NULL REFERENCES festivals (id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_festival_landmark_events_order UNIQUE (festival_id, sort_order),
    CONSTRAINT uk_festival_landmark_events_event UNIQUE (festival_id, event_festival_id)
);
CREATE INDEX ix_festival_landmark_events_event ON festival_landmark_events (event_festival_id);
COMMENT ON TABLE festival_landmark_events IS '명소와 연결한 행사(축제 id). 상세의 행사 배너에 쓴다';

INSERT INTO festival_landmarks (festival_id, end_date_status, lighting_status, pre_dawn_entry, created_at, updated_at)
SELECT id,
       CASE WHEN kind = 'TREE' THEN CASE WHEN is_date_confirmed THEN 'CONFIRMED' ELSE 'ESTIMATED' END END,
       CASE WHEN kind = 'TREE' THEN 'UNCONFIRMED' END,
       CASE WHEN kind = 'SUNRISE' THEN 'UNKNOWN' END,
       now(),
       now()
FROM festivals
WHERE kind IN ('TREE', 'SUNRISE');

INSERT INTO festival_editorials (festival_id, status, published_at, created_at, updated_at)
SELECT f.id, 'PUBLISHED', now(), now(), now()
FROM festivals f
WHERE f.kind IN ('TREE', 'SUNRISE')
  AND NOT EXISTS (SELECT 1 FROM festival_editorials e WHERE e.festival_id = f.id);
--rollback DROP TABLE festival_landmark_events; DROP TABLE festival_landmark_sources; DROP TABLE festival_landmark_date_rules; DROP TABLE festival_landmark_checks; DROP TABLE festival_landmark_photos; DROP TABLE festival_landmarks;
