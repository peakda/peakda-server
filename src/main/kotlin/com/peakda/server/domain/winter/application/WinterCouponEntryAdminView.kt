package com.peakda.server.domain.winter.application

import com.peakda.server.domain.winter.entity.WinterCouponReviewStatus
import java.time.Instant

data class WinterCouponEntryAdminView(
    val id: Long,
    val userId: Long,
    val nickname: String?,
    val instagramId: String?,
    val phone: String?,
    val reviewStatus: WinterCouponReviewStatus,
    val winner: Boolean,
    val submittedAt: Instant,
    val couponSentAt: Instant?,
    val purgedAt: Instant?,
)
