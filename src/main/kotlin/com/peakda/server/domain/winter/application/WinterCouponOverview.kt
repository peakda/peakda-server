package com.peakda.server.domain.winter.application

import java.time.Instant

data class WinterCouponOverview(
    val endsAt: Instant,
    val checkingCount: Long,
    val confirmedCount: Long,
    val excludedCount: Long,
    val winnerCount: Long,
    val sentCount: Long,
    val announcedAt: Instant?,
    val purgeAt: Instant?,
)
