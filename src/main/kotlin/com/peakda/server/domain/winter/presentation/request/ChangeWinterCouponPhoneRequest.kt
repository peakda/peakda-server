package com.peakda.server.domain.winter.presentation.request

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank

@Schema(description = "쿠폰 받을 번호 변경 요청")
data class ChangeWinterCouponPhoneRequest(
    @field:NotBlank
    @field:Schema(description = "010으로 시작하는 11자리. 하이픈은 있어도 된다", example = "010-1234-5678")
    val phone: String?,
)
