package com.peakda.server.domain.weather.application

import java.time.Instant
import java.time.ZoneId

/** 단기예보 격자와 그 날의 시각(0~23시). */
data class ForecastGridHour(
    val gridX: Int,
    val gridY: Int,
    val hour: Int,
) {
    companion object {
        private val KST: ZoneId = ZoneId.of("Asia/Seoul")
        private const val HALF_HOUR_MINUTES = 30
        private const val LAST_HOUR = 23

        /** [at] 에 가장 가까운 정시. 같은 날 안에서만 고른다. */
        fun nearest(gridX: Int, gridY: Int, at: Instant): ForecastGridHour {
            val local = at.atZone(KST)
            val hour = if (local.minute >= HALF_HOUR_MINUTES) local.hour + 1 else local.hour
            return ForecastGridHour(gridX, gridY, hour.coerceAtMost(LAST_HOUR))
        }
    }
}
