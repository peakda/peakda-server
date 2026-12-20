--liquibase formatted sql

--changeset peakda:20261220-012-delete-withdrawn-user-reactions
DELETE FROM spot_record_reactions r
WHERE NOT EXISTS (
    SELECT 1 FROM users u
    WHERE u.id = r.user_id
      AND u.status <> 'DEACTIVATED'
);
--rollback not required
