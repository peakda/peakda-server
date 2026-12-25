package com.peakda.server.domain.festival.landmark.repository

import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.entity.LandmarkEndDateStatus
import java.time.LocalDate

data class LandmarkAdminSearchCondition(
    val kinds: Collection<FestivalKind>,
    val nameKeyword: String? = null,
    val status: FestivalEditorialStatus? = null,
    val recheck: Recheck? = null,
    val ending: Ending? = null,
) {
    data class Recheck(
        val verifiedBefore: LocalDate,
        val uncertainEndDateStatuses: Collection<LandmarkEndDateStatus>,
        val activeOn: LocalDate,
        val confirmedEndDateStatus: LandmarkEndDateStatus,
    )

    data class Ending(
        val from: LocalDate,
        val to: LocalDate,
        val endDateStatus: LandmarkEndDateStatus,
    )
}
