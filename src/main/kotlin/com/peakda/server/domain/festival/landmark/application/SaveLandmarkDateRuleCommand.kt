package com.peakda.server.domain.festival.landmark.application

import com.peakda.server.domain.festival.landmark.entity.LandmarkDateRuleType
import java.time.LocalDate

data class SaveLandmarkDateRuleCommand(
    val startsOn: LocalDate,
    val endsOn: LocalDate,
    val ruleType: LandmarkDateRuleType,
    val content: String,
    val alternative: String?,
)
