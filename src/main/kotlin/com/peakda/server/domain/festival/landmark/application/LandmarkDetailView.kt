package com.peakda.server.domain.festival.landmark.application

import com.peakda.server.domain.festival.landmark.entity.LandmarkDateRuleType
import com.peakda.server.domain.festival.landmark.entity.LandmarkEndDateStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkLightingStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkParkingFee
import com.peakda.server.domain.festival.landmark.entity.LandmarkPlaceType
import com.peakda.server.domain.festival.landmark.entity.LandmarkPreDawnEntry
import com.peakda.server.domain.festival.landmark.entity.LandmarkSourceType
import com.peakda.server.domain.festival.landmark.entity.LandmarkStoreType
import com.peakda.server.domain.festival.landmark.entity.LandmarkUsageCondition
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

data class LandmarkDetailView(
    val spotId: Long?,
    val regionLabel: String?,
    val preDawnEntry: LandmarkPreDawnEntry?,
    val placeType: LandmarkPlaceType?,
    val storeType: LandmarkStoreType?,
    val endDateStatus: LandmarkEndDateStatus?,
    val lightingStatus: LandmarkLightingStatus?,
    val lightsOnAt: LocalTime?,
    val lightsOffAt: LocalTime?,
    val lightingNote: String?,
    val closedWeekdays: List<DayOfWeek>,
    val closedDaysNote: String?,
    val freeAdmission: Boolean,
    val usageConditions: List<LandmarkUsageCondition>,
    val checks: List<Check>,
    val photoUrls: List<String>,
    val photoCredit: String?,
    val parkingName: String?,
    val parkingAddress: String?,
    val parkingFee: LandmarkParkingFee?,
    val parkingNote: String?,
    val dateRules: List<DateRule>,
    val events: List<Event>,
    val sources: List<Source>,
) {
    data class Check(
        val title: String,
        val body: String,
    )

    data class DateRule(
        val startsOn: LocalDate,
        val endsOn: LocalDate,
        val ruleType: LandmarkDateRuleType,
        val content: String,
        val alternative: String?,
    )

    data class Event(
        val festivalId: Long,
        val name: String,
        val startsOn: LocalDate,
        val endsOn: LocalDate,
    )

    data class Source(
        val name: String,
        val url: String,
        val sourceType: LandmarkSourceType,
        val verifiedOn: LocalDate,
    )
}
