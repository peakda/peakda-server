package com.peakda.server.domain.winter.application

import com.peakda.server.domain.winter.entity.WinterType
import java.time.Instant

data class WinterSummaryView(
    val winterType: WinterType?,
    val testedAt: Instant?,
    val bingo: WinterBingoView?,
    val couponStatus: WinterCouponStatus?,
    val endsAt: Instant,
)
