package com.peakda.server.domain.winter.repository

import com.peakda.server.domain.winter.entity.WinterNotificationKind
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository

@Repository
class WinterNotificationDispatchRepository(private val jdbcTemplate: JdbcTemplate) {

    /** 이번에 처음 보내는 사용자만 돌려준다. */
    fun insertIfAbsent(kind: WinterNotificationKind, userIds: List<Long>): List<Long> =
        jdbcTemplate.queryForList(
            """
                INSERT INTO winter_notification_dispatches (kind, user_id, created_at)
                SELECT ?, user_id, now()
                FROM unnest(?::bigint[]) AS user_id
                ON CONFLICT (kind, user_id) DO NOTHING
                RETURNING user_id
            """,
            Long::class.java,
            kind.name,
            userIds.toTypedArray(),
        )

    fun deleteByUserId(userId: Long) {
        jdbcTemplate.update("DELETE FROM winter_notification_dispatches WHERE user_id = ?", userId)
    }
}
