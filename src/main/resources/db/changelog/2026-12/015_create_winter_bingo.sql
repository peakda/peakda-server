--liquibase formatted sql

--changeset peakda:20261225-015-create-winter-bingo
CREATE TABLE winter_test_results (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT      NOT NULL,
    winter_type TEXT        NOT NULL,
    tested_at   TIMESTAMPTZ NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_winter_test_results_user UNIQUE (user_id),
    CONSTRAINT ck_winter_test_results_type CHECK (winter_type IN ('OPR', 'OPM', 'OFR', 'OFM', 'CPR', 'CPM', 'CFR', 'CFM'))
);
COMMENT ON TABLE winter_test_results IS '겨울 취향 테스트의 최근 결과. 사용자당 1건';
COMMENT ON COLUMN winter_test_results.tested_at IS '테스트를 마친 시각. 더 최근 결과만 덮어쓴다';

CREATE TABLE winter_bingo_boards (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT      NOT NULL,
    started_at      TIMESTAMPTZ NOT NULL,
    seen_line_count INTEGER     NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_winter_bingo_boards_user UNIQUE (user_id)
);
COMMENT ON TABLE winter_bingo_boards IS '겨울 빙고판. 사용자당 1개';
COMMENT ON COLUMN winter_bingo_boards.seen_line_count IS '축하 화면을 이미 보여 준 줄 수';

CREATE TABLE winter_bingo_completions (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT      NOT NULL,
    mission         TEXT        NOT NULL,
    completed_at    TIMESTAMPTZ NOT NULL,
    partner_user_id BIGINT,
    together_role   TEXT,
    notice_seen     BOOLEAN     NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_winter_bingo_completions_user_mission UNIQUE (user_id, mission),
    CONSTRAINT ck_winter_bingo_completions_mission CHECK (mission IN (
        'WINTER_TEST', 'SAVE_SPOT', 'TOGETHER_TEST', 'TOGETHER_RECOMMEND',
        'RECORD_WINTER', 'RECORD_TREE', 'RECORD_SNOW', 'RECORD_SUNRISE', 'RECORD_TWO_SPOTS'
    )),
    CONSTRAINT ck_winter_bingo_completions_role CHECK (together_role IN ('INVITER', 'INVITEE'))
);
CREATE INDEX ix_winter_bingo_completions_partner ON winter_bingo_completions (partner_user_id) WHERE partner_user_id IS NOT NULL;
COMMENT ON TABLE winter_bingo_completions IS '채운 빙고 칸. 찜을 풀거나 기록을 지워도 비우지 않는다';
COMMENT ON COLUMN winter_bingo_completions.partner_user_id IS '함께 칸을 채운 친구. 친구가 탈퇴하면 NULL';
COMMENT ON COLUMN winter_bingo_completions.together_role IS '함께 칸에서 내 역할 (INVITER, INVITEE). 혼자 채운 칸은 NULL';
COMMENT ON COLUMN winter_bingo_completions.notice_seen IS '함께 칸 완료 소식을 봤는지. 혼자 채운 칸은 항상 TRUE';

CREATE TABLE winter_invites (
    id         BIGSERIAL PRIMARY KEY,
    code       TEXT        NOT NULL,
    inviter_id BIGINT      NOT NULL,
    mission    TEXT        NOT NULL,
    spot_id    BIGINT,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_winter_invites_code UNIQUE (code),
    CONSTRAINT ck_winter_invites_mission CHECK (
        (mission = 'TOGETHER_TEST' AND spot_id IS NULL) OR (mission = 'TOGETHER_RECOMMEND' AND spot_id IS NOT NULL)
    )
);
CREATE UNIQUE INDEX uk_winter_invites_inviter_mission_spot ON winter_invites (inviter_id, mission, COALESCE(spot_id, 0));
COMMENT ON TABLE winter_invites IS '빙고 함께 칸 초대. 같은 미션·명소는 같은 코드를 쓴다';

CREATE TABLE winter_invite_acceptances (
    id          BIGSERIAL PRIMARY KEY,
    invite_id   BIGINT      NOT NULL,
    invitee_id  BIGINT      NOT NULL,
    accepted_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_winter_invite_acceptances_invite_invitee UNIQUE (invite_id, invitee_id)
);
CREATE INDEX ix_winter_invite_acceptances_invitee ON winter_invite_acceptances (invitee_id);
COMMENT ON TABLE winter_invite_acceptances IS '초대 코드로 들어와 로그인한 친구. 조건을 먼저 채운 1명만 함께 칸을 완료한다';
--rollback DROP TABLE winter_invite_acceptances;
--rollback DROP TABLE winter_invites;
--rollback DROP TABLE winter_bingo_completions;
--rollback DROP TABLE winter_bingo_boards;
--rollback DROP TABLE winter_test_results;
