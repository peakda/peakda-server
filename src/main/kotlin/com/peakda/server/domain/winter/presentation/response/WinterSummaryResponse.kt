package com.peakda.server.domain.winter.presentation.response

import com.peakda.server.domain.winter.application.WinterCouponStatus
import com.peakda.server.domain.winter.application.WinterSummaryView
import com.peakda.server.domain.winter.entity.WinterType
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(description = "내 겨울 이벤트 요약. 탐색 배너와 My 카드가 쓴다")
data class WinterSummaryResponse(
    @field:Schema(description = "겨울 유형. 테스트하지 않았으면 null", example = "cfm", nullable = true)
    val winterType: WinterType?,

    @field:Schema(description = "테스트한 시각", nullable = true)
    val testedAt: Instant?,

    @field:Schema(description = "내 빙고판. 시작하지 않았으면 null", nullable = true)
    val bingo: WinterBingoResponse?,

    @field:Schema(description = "쿠폰 응모 상태. 응모하지 않았으면 null", example = "CHECKING", nullable = true)
    val couponStatus: WinterCouponStatus?,

    @field:Schema(description = "마감 직후 시각", example = "2027-02-28T15:00:00Z")
    val endsAt: Instant,
) {
    companion object {
        fun from(view: WinterSummaryView): WinterSummaryResponse = WinterSummaryResponse(
            winterType = view.winterType,
            testedAt = view.testedAt,
            bingo = view.bingo?.let(WinterBingoResponse::from),
            couponStatus = view.couponStatus,
            endsAt = view.endsAt,
        )
    }
}
