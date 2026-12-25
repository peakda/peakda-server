package com.peakda.server.domain.winter.presentation.response

import com.peakda.server.domain.winter.application.WinterCouponOverview
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(description = "겨울 쿠폰 응모 현황")
data class WinterCouponOverviewResponse(
    @field:Schema(description = "마감 직후 시각. 이때부터 추첨할 수 있다", example = "2027-02-28T15:00:00Z")
    val endsAt: Instant,

    @field:Schema(description = "확인 전 응모 수", example = "3")
    val checkingCount: Long,

    @field:Schema(description = "확인 완료 응모 수. 당첨자를 포함한다", example = "40")
    val confirmedCount: Long,

    @field:Schema(description = "제외한 응모 수", example = "2")
    val excludedCount: Long,

    @field:Schema(description = "뽑은 당첨자 수", example = "10")
    val winnerCount: Long,

    @field:Schema(description = "쿠폰을 보낸 수", example = "0")
    val sentCount: Long,

    @field:Schema(description = "발표한 시각. 발표 전이면 null", nullable = true)
    val announcedAt: Instant?,

    @field:Schema(description = "응모자의 아이디·번호·캡처를 지우기 시작하는 시각. 발표 전이면 null", nullable = true)
    val purgeAt: Instant?,
) {
    companion object {
        fun from(overview: WinterCouponOverview): WinterCouponOverviewResponse = WinterCouponOverviewResponse(
            endsAt = overview.endsAt,
            checkingCount = overview.checkingCount,
            confirmedCount = overview.confirmedCount,
            excludedCount = overview.excludedCount,
            winnerCount = overview.winnerCount,
            sentCount = overview.sentCount,
            announcedAt = overview.announcedAt,
            purgeAt = overview.purgeAt,
        )
    }
}
