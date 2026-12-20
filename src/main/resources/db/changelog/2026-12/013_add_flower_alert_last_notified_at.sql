--liquibase formatted sql

--changeset peakda:20261220-013-add-flower-alert-last-notified-at
ALTER TABLE flower_alert_subscriptions ADD COLUMN last_notified_at TIMESTAMPTZ;
CREATE INDEX ix_flower_alert_subscriptions_flower_id ON flower_alert_subscriptions (flower, id);
COMMENT ON TABLE flower_alert_subscriptions IS '꽃 단위 소식 알림 구독(피드 작년 기록 배너·도감 기록 없음 화면). 그 꽃의 최근 방문 기록이 게시되면 알림을 보낸다';
COMMENT ON COLUMN flower_alert_subscriptions.last_notified_at IS '마지막 꽃 소식 알림 발송 시각. 이후 180일 안에는 다시 보내지 않는다';
COMMENT ON COLUMN notifications.type IS '알림 종류 (TIMING, FOLLOW, REACTION, NOTICE, FLOWER)';
--rollback COMMENT ON COLUMN notifications.type IS '알림 종류 (TIMING, FOLLOW, REACTION, NOTICE)';
--rollback COMMENT ON TABLE flower_alert_subscriptions IS '꽃 단위 소식 알림 구독(피드 작년 기록 배너·도감 기록 없음 화면). 발송 조건은 후속 작업에서 정한다';
--rollback DROP INDEX ix_flower_alert_subscriptions_flower_id;
--rollback ALTER TABLE flower_alert_subscriptions DROP COLUMN last_notified_at;
