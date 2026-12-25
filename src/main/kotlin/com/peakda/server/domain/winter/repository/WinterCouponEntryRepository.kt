package com.peakda.server.domain.winter.repository

import com.peakda.server.domain.winter.entity.WinterCouponEntry
import com.peakda.server.domain.winter.entity.WinterCouponReviewStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface WinterCouponEntryRepository : JpaRepository<WinterCouponEntry, Long> {
    fun findByUserId(userId: Long): WinterCouponEntry?
    fun findByReviewStatus(reviewStatus: WinterCouponReviewStatus, pageable: Pageable): Page<WinterCouponEntry>
    fun findByWinnerTrue(pageable: Pageable): Page<WinterCouponEntry>
    fun countByReviewStatus(reviewStatus: WinterCouponReviewStatus): Long
    fun countByWinnerTrue(): Long
    fun countByCouponSentAtIsNotNull(): Long
    fun existsByPurgedAtIsNull(): Boolean
    fun findTop500ByPurgedAtIsNullOrderById(): List<WinterCouponEntry>

    @Query("SELECT e.id FROM WinterCouponEntry e WHERE e.reviewStatus = :status AND e.winner = false")
    fun findNonWinnerIds(status: WinterCouponReviewStatus): List<Long>

    @Query("SELECT e.userId FROM WinterCouponEntry e WHERE e.userId > :userId ORDER BY e.userId")
    fun findUserIdsAfter(userId: Long, pageable: Pageable): List<Long>

    @Query("SELECT e.userId FROM WinterCouponEntry e WHERE e.userId IN :userIds")
    fun findUserIdsIn(userIds: Collection<Long>): Set<Long>
}
