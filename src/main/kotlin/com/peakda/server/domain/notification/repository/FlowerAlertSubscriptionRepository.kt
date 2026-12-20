package com.peakda.server.domain.notification.repository

import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.notification.entity.FlowerAlertSubscription
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

interface FlowerAlertSubscriptionRepository : JpaRepository<FlowerAlertSubscription, Long> {

    @Query("SELECT s.flower FROM FlowerAlertSubscription s WHERE s.userId = :userId")
    fun findFlowersByUserId(@Param("userId") userId: Long): List<CollectionFlower>

    fun existsByUserIdAndFlower(userId: Long, flower: CollectionFlower): Boolean

    /** 구독을 멱등하게 추가한다. 새로 추가하면 1, 이미 있으면 0. */
    @Modifying
    @Query(
        value = """
            INSERT INTO flower_alert_subscriptions (user_id, flower, created_at, updated_at)
            VALUES (:userId, :flower, now(), now())
            ON CONFLICT ON CONSTRAINT uk_flower_alert_subscriptions_user_flower DO NOTHING
        """,
        nativeQuery = true,
    )
    fun insertIfAbsent(@Param("userId") userId: Long, @Param("flower") flower: String): Int

    @Query(
        value = """
            SELECT * FROM flower_alert_subscriptions
            WHERE flower = :flower
              AND id > :afterId
              AND user_id <> ALL(CAST(:excludedUserIds AS bigint[]))
              AND (last_notified_at IS NULL OR last_notified_at < :threshold)
            ORDER BY id
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
        """,
        nativeQuery = true,
    )
    fun lockDue(
        @Param("flower") flower: String,
        @Param("afterId") afterId: Long,
        @Param("excludedUserIds") excludedUserIds: LongArray,
        @Param("threshold") threshold: Instant,
        @Param("limit") limit: Int,
    ): List<FlowerAlertSubscription>

    @Modifying
    @Query("UPDATE FlowerAlertSubscription s SET s.lastNotifiedAt = :now, s.updatedAt = :now WHERE s.id IN :ids")
    fun markNotified(@Param("ids") ids: Collection<Long>, @Param("now") now: Instant): Int

    @Modifying
    @Query("DELETE FROM FlowerAlertSubscription s WHERE s.userId = :userId AND s.flower = :flower")
    fun deleteByUserIdAndFlower(@Param("userId") userId: Long, @Param("flower") flower: CollectionFlower): Int

    @Modifying
    @Query("DELETE FROM FlowerAlertSubscription s WHERE s.userId = :userId")
    fun deleteAllByUserId(@Param("userId") userId: Long): Int
}
