package com.peakda.server.domain.festival.landmark.application

import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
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
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

data class LandmarkAdminDetailView(
    val festivalId: Long,
    val kind: FestivalKind,
    val status: FestivalEditorialStatus,
    val publishedAt: Instant?,
    val name: String,
    val viewpointName: String,
    val regionLabel: String?,
    val roadAddress: String?,
    val latitude: Double?,
    val longitude: Double?,
    val tourApiContentId: String?,
    val spotId: Long?,
    val preDawnEntry: LandmarkPreDawnEntry?,
    val placeType: LandmarkPlaceType?,
    val storeType: LandmarkStoreType?,
    val startsOn: LocalDate?,
    val endsOn: LocalDate?,
    val endDateStatus: LandmarkEndDateStatus?,
    val lightingStatus: LandmarkLightingStatus?,
    val lightsOnAt: LocalTime?,
    val lightsOffAt: LocalTime?,
    val lightingNote: String?,
    val operatingHours: String?,
    val closedWeekdays: List<DayOfWeek>,
    val closedDaysNote: String?,
    val freeAdmission: Boolean,
    val admissionFee: String?,
    val usageConditions: List<LandmarkUsageCondition>,
    val intro: String?,
    val tips: List<TextItem>,
    val checks: List<TextItem>,
    val photos: List<Photo>,
    val photoCredit: String?,
    val parkingName: String?,
    val parkingAddress: String?,
    val parkingFee: LandmarkParkingFee?,
    val parkingNote: String?,
    val transit: String?,
    val periodNote: String?,
    val placeNote: String?,
    val operatingHoursNote: String?,
    val admissionFeeNote: String?,
    val caution: String?,
    val cautionNote: String?,
    val directionsCar: String?,
    val dateRules: List<DateRule>,
    val events: List<Event>,
    val sources: List<Source>,
) {
    data class TextItem(
        val title: String,
        val body: String,
    )

    data class Photo(
        val imageKey: String,
        val previewUrl: String?,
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
        val startsOn: LocalDate?,
        val endsOn: LocalDate?,
    )

    data class Source(
        val name: String,
        val url: String,
        val sourceType: LandmarkSourceType,
        val verifiedOn: LocalDate,
    )
}
