--liquibase formatted sql

--changeset peakda:20261225-018-create-winter-texts
CREATE TABLE winter_push_messages (
    message_key TEXT        PRIMARY KEY,
    title       TEXT        NOT NULL,
    body        TEXT        NOT NULL,
    updated_by  BIGINT,
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL
);
COMMENT ON TABLE winter_push_messages IS '겨울 이벤트 푸시 문구. 상황마다 한 행이며 백오피스에서 고친다';
COMMENT ON COLUMN winter_push_messages.message_key IS '보내는 상황 (WinterPushMessageKey)';
COMMENT ON COLUMN winter_push_messages.body IS '본문. {친구}·{마감일} 은 보낼 때 값으로 바뀐다';
COMMENT ON COLUMN winter_push_messages.updated_by IS '마지막으로 고친 관리자 id. 처음 넣은 문구는 NULL';

INSERT INTO winter_push_messages (message_key, title, body, created_at, updated_at) VALUES
    ('TOGETHER_COMPLETED', '함께 칸을 채웠어요', '{친구}님과 함께 겨울 빙고 칸을 채웠어요.', now(), now()),
    ('FIRST_LINE', '겨울 빙고 첫 줄 완성', '한 줄을 채웠어요. 남은 칸도 채워 보세요.', now(), now()),
    ('ALL_CLEAR', '겨울 빙고 올클리어', '9칸을 모두 채웠어요. 커피 쿠폰에 응모해 보세요.', now(), now()),
    ('DEADLINE_BINGO', '겨울 빙고가 곧 끝나요', '{마감일}까지 남은 칸을 채울 수 있어요.', now(), now()),
    ('DEADLINE_COUPON', '커피 쿠폰 응모가 곧 끝나요', '{마감일}까지 응모할 수 있어요.', now(), now()),
    ('COUPON_ANNOUNCED', '커피 쿠폰 당첨자를 발표했어요', '응모 결과를 확인해 보세요.', now(), now());

CREATE TABLE winter_consent_texts (
    version    INT         PRIMARY KEY,
    title      TEXT        NOT NULL,
    body       TEXT        NOT NULL,
    created_by BIGINT,
    created_at TIMESTAMPTZ NOT NULL
);
COMMENT ON TABLE winter_consent_texts IS '쿠폰 응모의 개인정보 동의 문구. 고칠 때마다 새 버전을 쌓고 지우지 않는다. 응모 기록의 consent_version 이 v<version> 으로 가리킨다';
COMMENT ON COLUMN winter_consent_texts.created_by IS '문구를 저장한 관리자 id. 처음 넣은 문구는 NULL';

INSERT INTO winter_consent_texts (version, title, body, created_at) VALUES (
    1,
    '개인정보 수집·이용 동의 (필수)',
    E'수집 항목: 인스타그램 아이디, 휴대폰 번호, 스토리 캡처\n이용 목적: 응모 확인, 당첨 안내, 쿠폰 발송\n보관 기간: 당첨자 발표 후 30일 이내 파기',
    now()
);
--rollback DROP TABLE winter_consent_texts;
--rollback DROP TABLE winter_push_messages;
