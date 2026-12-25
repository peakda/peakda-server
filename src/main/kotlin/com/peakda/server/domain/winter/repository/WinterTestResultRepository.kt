package com.peakda.server.domain.winter.repository

import com.peakda.server.domain.winter.entity.WinterTestResult
import java.time.Instant
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface WinterTestResultRepository : JpaRepository<WinterTestResult, Long> {
    fun findByUserId(userId: Long): WinterTestResult?
    fun findByUserIdIn(userIds: Collection<Long>): List<WinterTestResult>
    fun existsByUserId(userId: Long): Boolean
    fun deleteByUserId(userId: Long)

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
        value = """
            INSERT INTO winter_test_results (user_id, winter_type, tested_at, created_at, updated_at)
            VALUES (:userId, :winterType, :testedAt, now(), now())
            ON CONFLICT (user_id) DO UPDATE
            SET winter_type = EXCLUDED.winter_type, tested_at = EXCLUDED.tested_at, updated_at = now()
            WHERE winter_test_results.tested_at < EXCLUDED.tested_at
        """,
        nativeQuery = true,
    )
    fun upsertIfNewer(userId: Long, winterType: String, testedAt: Instant): Int

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
        value = """
            INSERT INTO winter_test_results (user_id, winter_type, tested_at, created_at, updated_at)
            VALUES (:userId, :winterType, :testedAt, now(), now())
            ON CONFLICT (user_id) DO NOTHING
        """,
        nativeQuery = true,
    )
    fun insertIfAbsent(userId: Long, winterType: String, testedAt: Instant): Int
}
