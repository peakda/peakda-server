package com.peakda.server.domain.festival.landmark.application

import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.entity.LandmarkEndDateStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkPlaceType
import com.peakda.server.domain.festival.landmark.entity.LandmarkStoreType
import java.time.LocalDate

data class LandmarkAdminSummaryView(
    val festivalId: Long,
    val kind: FestivalKind,
    val name: String,
    val regionLabel: String?,
    val placeType: LandmarkPlaceType?,
    val storeType: LandmarkStoreType?,
    val status: FestivalEditorialStatus,
    val startsOn: LocalDate?,
    val endsOn: LocalDate?,
    val endDateStatus: LandmarkEndDateStatus?,
    val lastVerifiedOn: LocalDate?,
    val needsRecheck: Boolean,
    val endsInDays: Long?,
)
