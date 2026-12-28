package com.peakda.server.domain.festival.landmark.application

import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.entity.LandmarkEndDateStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkLightingStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkParkingFee
import com.peakda.server.domain.festival.landmark.entity.LandmarkPlaceType
import com.peakda.server.domain.festival.landmark.entity.LandmarkPreDawnEntry
import com.peakda.server.domain.festival.landmark.entity.LandmarkStoreType
import com.peakda.server.domain.festival.landmark.entity.LandmarkUsageCondition
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

data class SaveLandmarkCommand(
    val kind: FestivalKind,
    val name: String,
    val viewpointName: String,
    val regionLabel: String?,
    val roadAddress: String?,
    val latitude: Double?,
    val longitude: Double?,
    val tourApiContentId: String?,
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
    val closedWeekdays: Set<DayOfWeek>,
    val closedDaysNote: String?,
    val freeAdmission: Boolean,
    val admissionFee: String?,
    val usageConditions: Set<LandmarkUsageCondition>,
    val intro: String?,
    val tips: List<SaveLandmarkTextItemCommand>,
    val checks: List<SaveLandmarkTextItemCommand>,
    val photoKeys: List<String>,
    val photoCredit: String?,
    val parkingName: String?,
    val parkingAddress: String?,
    val parkingFee: LandmarkParkingFee?,
    val parkingNote: String?,
    val transit: String?,
    val notes: SaveLandmarkNotesCommand = SaveLandmarkNotesCommand(),
    val dateRules: List<SaveLandmarkDateRuleCommand>,
    val eventFestivalIds: List<Long>,
    val sources: List<SaveLandmarkSourceCommand>,
)
