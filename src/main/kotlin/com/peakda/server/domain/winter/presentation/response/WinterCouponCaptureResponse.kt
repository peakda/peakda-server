package com.peakda.server.domain.winter.presentation.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "스토리 캡처 조회 주소")
data class WinterCouponCaptureResponse(
    @field:Schema(description = "몇 분 뒤 만료되는 이미지 주소")
    val url: String,
)
