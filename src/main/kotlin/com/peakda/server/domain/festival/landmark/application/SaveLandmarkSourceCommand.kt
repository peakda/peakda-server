package com.peakda.server.domain.festival.landmark.application

import com.peakda.server.domain.festival.landmark.entity.LandmarkSourceType
import java.time.LocalDate

data class SaveLandmarkSourceCommand(
    val name: String,
    val url: String,
    val sourceType: LandmarkSourceType,
    val verifiedOn: LocalDate,
)
