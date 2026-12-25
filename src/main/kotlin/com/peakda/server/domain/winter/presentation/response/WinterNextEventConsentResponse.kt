package com.peakda.server.domain.winter.presentation.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "다음 이벤트 소식 받기 동의")
data class WinterNextEventConsentResponse(
    @field:Schema(description = "동의 여부", example = "true")
    val agreed: Boolean,
)
