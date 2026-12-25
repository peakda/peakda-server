package com.peakda.server.domain.winter.presentation.request

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull

@Schema(description = "겨울 쿠폰 추첨 요청")
data class DrawWinterCouponRequest(
    @field:NotNull
    @field:Min(1)
    @field:Max(1000)
    @field:Schema(description = "전체 당첨자 수. 이미 뽑은 사람을 포함한다", example = "10")
    val winnerCount: Int?,
)
