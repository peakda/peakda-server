package com.peakda.server.domain.festival.landmark.presentation.request

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotNull

@Schema(description = "명소에 연결할 기록 스팟")
data class LinkLandmarkSpotRequest(
    @field:NotNull
    @field:Schema(description = "연결할 스팟 id", example = "1024")
    val spotId: Long?,
)
