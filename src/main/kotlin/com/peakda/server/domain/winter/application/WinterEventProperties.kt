package com.peakda.server.domain.winter.application

import java.time.Instant
import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * @property endsAt 마감 직후 시각. 이 시각부터 칸을 채우거나 응모할 수 없다.
 * @property backfillFrom 이 시각 이후의 찜과 게시한 기록만 칸으로 인정한다.
 */
@ConfigurationProperties(prefix = "peakda.winter-event")
data class WinterEventProperties(
    val endsAt: Instant = Instant.parse("2027-02-28T15:00:00Z"),
    val backfillFrom: Instant = Instant.parse("2026-11-30T15:00:00Z"),
) {
    fun isEnded(now: Instant): Boolean = !now.isBefore(endsAt)
}
