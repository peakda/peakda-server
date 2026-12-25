package com.peakda.server.domain.festival.landmark.presentation.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "명소에 연결된 기록 스팟")
data class LandmarkSpotResponse(
    @field:Schema(description = "스팟 id", example = "1024")
    val spotId: Long,
)
