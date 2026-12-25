package com.peakda.server.domain.winter.application

import java.time.Duration
import java.time.Instant
import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * @property endsAt 마감 직후 시각. 이 시각부터 칸을 채우거나 응모할 수 없다.
 * @property backfillFrom 이 시각 이후의 찜과 게시한 기록만 칸으로 인정한다.
 * @property remindAt 마감 안내 알림을 보내기 시작하는 시각.
 * @property couponRetention 발표 후 응모자의 아이디·번호·캡처를 보관하는 기간. 30일 안에 지운다고 안내하므로 하루 여유를 둔다.
 */
@ConfigurationProperties(prefix = "peakda.winter-event")
data class WinterEventProperties(
    val endsAt: Instant = Instant.parse("2027-02-28T15:00:00Z"),
    val backfillFrom: Instant = Instant.parse("2026-11-30T15:00:00Z"),
    val remindAt: Instant = Instant.parse("2027-02-25T01:00:00Z"),
    val couponRetention: Duration = Duration.ofDays(29),
) {
    fun isEnded(now: Instant): Boolean = !now.isBefore(endsAt)

    fun couponPurgeAt(announcedAt: Instant): Instant = announcedAt.plus(couponRetention)
}
