package com.peakda.server.domain.winter.presentation.request

import com.peakda.server.domain.winter.entity.WinterCouponReviewStatus
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotNull
import java.time.Instant

@Schema(description = "겨울 쿠폰 응모 확인 요청")
data class ReviewWinterCouponEntryRequest(
    @field:NotNull
    @field:Schema(description = "확인 결과. CHECKING 으로 되돌릴 수도 있다", example = "CONFIRMED")
    val status: WinterCouponReviewStatus?,

    @field:NotNull
    @field:Schema(description = "화면에서 본 응모의 submittedAt. 그 뒤 응모자가 내용을 바꿨으면 409", example = "2027-01-10T03:00:00Z")
    val submittedAt: Instant?,
)
