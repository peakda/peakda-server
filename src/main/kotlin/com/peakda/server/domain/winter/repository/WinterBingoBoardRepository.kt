package com.peakda.server.domain.winter.repository

import com.peakda.server.domain.winter.entity.WinterBingoBoard
import jakarta.persistence.LockModeType
import java.time.Instant
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface WinterBingoBoardRepository : JpaRepository<WinterBingoBoard, Long> {
    fun findByUserId(userId: Long): WinterBingoBoard?
    fun deleteByUserId(userId: Long)

    @Query("SELECT b.userId FROM WinterBingoBoard b WHERE b.userId > :userId ORDER BY b.userId")
    fun findUserIdsAfter(userId: Long, pageable: Pageable): List<Long>

    /** 서로 초대한 두 사람이 동시에 완료해도 교착되지 않도록 사용자 id 순서로 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM WinterBingoBoard b WHERE b.userId IN :userIds ORDER BY b.userId")
    fun findByUserIdInForUpdate(userIds: Collection<Long>): List<WinterBingoBoard>

    @Modifying(flushAutomatically = true)
    @Query(
        value = """
            INSERT INTO winter_bingo_boards (user_id, started_at, seen_line_count, created_at, updated_at)
            VALUES (:userId, :startedAt, 0, now(), now())
            ON CONFLICT (user_id) DO NOTHING
        """,
        nativeQuery = true,
    )
    fun insertIfAbsent(userId: Long, startedAt: Instant): Int
}
