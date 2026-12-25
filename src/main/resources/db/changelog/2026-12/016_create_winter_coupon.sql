--liquibase formatted sql

--changeset peakda:20261225-016-create-winter-coupon
CREATE TABLE winter_coupon_entries (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT      NOT NULL,
    instagram_id    TEXT,
    phone           TEXT,
    capture_key     TEXT,
    consent_version TEXT        NOT NULL,
    consented_at    TIMESTAMPTZ NOT NULL,
    review_status   TEXT        NOT NULL,
    winner          BOOLEAN     NOT NULL DEFAULT FALSE,
    submitted_at    TIMESTAMPTZ NOT NULL,
    coupon_sent_at  TIMESTAMPTZ,
    purged_at       TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_winter_coupon_entries_user UNIQUE (user_id),
    CONSTRAINT ck_winter_coupon_entries_review CHECK (review_status IN ('CHECKING', 'CONFIRMED', 'EXCLUDED')),
    CONSTRAINT ck_winter_coupon_entries_winner CHECK (NOT winner OR review_status = 'CONFIRMED'),
    CONSTRAINT ck_winter_coupon_entries_purged CHECK (
        (purged_at IS NULL AND instagram_id IS NOT NULL AND phone IS NOT NULL AND capture_key IS NOT NULL)
        OR (purged_at IS NOT NULL AND instagram_id IS NULL AND phone IS NULL AND capture_key IS NULL)
    )
);
CREATE INDEX ix_winter_coupon_entries_review ON winter_coupon_entries (review_status, id);
COMMENT ON TABLE winter_coupon_entries IS '겨울 빙고 커피 쿠폰 응모. 사용자당 1건';
COMMENT ON COLUMN winter_coupon_entries.capture_key IS '스토리 캡처의 비공개 버킷 key';
COMMENT ON COLUMN winter_coupon_entries.consent_version IS '동의한 개인정보 수집 문구의 버전';
COMMENT ON COLUMN winter_coupon_entries.submitted_at IS '마지막으로 응모 내용을 낸 시각. 관리자가 본 내용과 같은지 비교하는 데도 쓴다';
COMMENT ON COLUMN winter_coupon_entries.purged_at IS '아이디·번호·캡처를 지운 시각';

CREATE TABLE winter_event_state (
    id                         BIGINT PRIMARY KEY,
    announced_at               TIMESTAMPTZ,
    announced_by               BIGINT,
    announcement_dispatched_at TIMESTAMPTZ,
    reminder_dispatched_at     TIMESTAMPTZ,
    CONSTRAINT ck_winter_event_state_single CHECK (id = 1)
);
INSERT INTO winter_event_state (id) VALUES (1);
COMMENT ON TABLE winter_event_state IS '겨울 이벤트의 발표와 일괄 알림 진행 상태. 한 행만 쓴다';

CREATE TABLE winter_capture_deletions (
    object_key   TEXT PRIMARY KEY,
    delete_after TIMESTAMPTZ NOT NULL
);
COMMENT ON TABLE winter_capture_deletions IS '비공개 버킷에서 지울 캡처. 올리기 전에 적어 두고 응모가 저장되면 빼서, 실패한 업로드가 남지 않게 한다';

CREATE TABLE winter_notification_dispatches (
    kind       TEXT        NOT NULL,
    user_id    BIGINT      NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_winter_notification_dispatches PRIMARY KEY (kind, user_id),
    CONSTRAINT ck_winter_notification_dispatches_kind CHECK (kind IN ('DEADLINE_REMINDER', 'COUPON_ANNOUNCED'))
);
CREATE INDEX ix_winter_notification_dispatches_user ON winter_notification_dispatches (user_id);
COMMENT ON TABLE winter_notification_dispatches IS '일괄 알림을 이미 받은 사용자. 중간에 끊겨도 두 번 보내지 않는다';

CREATE TABLE winter_next_event_consents (
    user_id         BIGINT PRIMARY KEY,
    agreed          BOOLEAN     NOT NULL,
    consent_version TEXT        NOT NULL,
    changed_at      TIMESTAMPTZ NOT NULL
);
COMMENT ON TABLE winter_next_event_consents IS '다음 이벤트 소식 받기(마케팅 알림) 동의';

COMMENT ON COLUMN notifications.type IS '알림 종류 (TIMING, FOLLOW, REACTION, NOTICE, FLOWER, WINTER)';
COMMENT ON COLUMN notifications.link_url IS 'EXTERNAL 이면 외부 링크, WINTER 알림이면 /winter 로 시작하는 웹 경로';
--rollback COMMENT ON COLUMN notifications.type IS '알림 종류 (TIMING, FOLLOW, REACTION, NOTICE, FLOWER)';
--rollback COMMENT ON COLUMN notifications.link_url IS 'EXTERNAL 일 때 이동할 외부 링크';
--rollback DROP TABLE winter_next_event_consents;
--rollback DROP TABLE winter_notification_dispatches;
--rollback DROP TABLE winter_capture_deletions;
--rollback DROP TABLE winter_event_state;
--rollback DROP TABLE winter_coupon_entries;
