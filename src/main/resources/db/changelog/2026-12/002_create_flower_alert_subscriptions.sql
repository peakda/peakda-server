--liquibase formatted sql

--changeset peakda:20261202-002-create-flower-alert-subscriptions
CREATE TABLE flower_alert_subscriptions (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT      NOT NULL,
    flower     TEXT        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_flower_alert_subscriptions_user_flower UNIQUE (user_id, flower),
    CONSTRAINT ck_flower_alert_subscriptions_flower CHECK (flower IN (
        'PLUM', 'CHERRY', 'FORSYTHIA', 'AZALEA_KR', 'AZALEA', 'CANOLA', 'TULIP',
        'HYDRANGEA', 'LOTUS', 'SUNFLOWER',
        'BUCKWHEAT', 'COSMOS', 'PINK_MUHLY', 'SILVERGRASS', 'CHRYSANTHEMUM', 'MAPLE', 'GINKGO',
        'CAMELLIA', 'CHRISTMAS_TREE'
    ))
);
COMMENT ON TABLE flower_alert_subscriptions IS '꽃 단위 소식 알림 구독(피드 작년 기록 배너·도감 기록 없음 화면). 발송 조건은 후속 작업에서 정한다';
COMMENT ON COLUMN flower_alert_subscriptions.user_id IS '구독한 사용자 id';
COMMENT ON COLUMN flower_alert_subscriptions.flower IS '구독한 도감 꽃(CollectionFlower)';
--rollback DROP TABLE flower_alert_subscriptions;
