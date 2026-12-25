package com.peakda.server.domain.winter.application

import com.peakda.server.domain.winter.entity.WinterCouponEntry
import com.peakda.server.domain.winter.entity.WinterCouponReviewStatus

enum class WinterCouponStatus {
    CHECKING,
    CONFIRMED,
    WON,
    LOST,
    EXCLUDED,
    ;

    companion object {
        /** 발표 전에는 추첨 결과를 드러내지 않는다. */
        fun of(entry: WinterCouponEntry, announced: Boolean): WinterCouponStatus = when {
            entry.reviewStatus == WinterCouponReviewStatus.EXCLUDED -> EXCLUDED
            announced -> if (entry.winner) WON else LOST
            entry.reviewStatus == WinterCouponReviewStatus.CONFIRMED -> CONFIRMED
            else -> CHECKING
        }
    }
}
