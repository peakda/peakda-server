package com.peakda.server.domain.winter.presentation.request

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotNull

@Schema(description = "겨울 쿠폰 발송 표시 요청")
data class MarkWinterCouponSentRequest(
    @field:NotNull
    @field:Schema(description = "보냈으면 true. 잘못 눌렀으면 false 로 되돌린다", example = "true")
    val sent: Boolean?,
)
