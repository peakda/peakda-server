package com.peakda.server.domain.winter.repository

import com.peakda.server.domain.winter.entity.WinterBingoCompletion
import com.peakda.server.domain.winter.entity.WinterMission
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface WinterBingoCompletionRepository : JpaRepository<WinterBingoCompletion, Long> {
    fun findByUserId(userId: Long): List<WinterBingoCompletion>
    fun findByUserIdAndMission(userId: Long, mission: WinterMission): WinterBingoCompletion?
    fun existsByUserIdAndMission(userId: Long, mission: WinterMission): Boolean
    fun countByUserId(userId: Long): Int
    fun deleteByUserId(userId: Long)

    @Query("SELECT c.userId FROM WinterBingoCompletion c WHERE c.userId IN :userIds GROUP BY c.userId HAVING COUNT(c) = :count")
    fun findUserIdsWithCount(userIds: Collection<Long>, count: Long): Set<Long>

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE WinterBingoCompletion c SET c.partnerUserId = NULL WHERE c.partnerUserId = :userId")
    fun clearPartner(userId: Long): Int
}
