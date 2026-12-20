package com.peakda.server.domain.festival.landmark.application

import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.entity.LandmarkEndDateStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkLightingStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkPlaceType
import com.peakda.server.domain.festival.landmark.entity.LandmarkStoreType
import java.time.LocalDate
import java.time.LocalTime

data class LandmarkPublishRequirement(
    val kind: FestivalKind,
    val regionLabel: String?,
    val latitude: Double?,
    val longitude: Double?,
    val sourceCount: Int,
    val placeType: LandmarkPlaceType?,
    val storeType: LandmarkStoreType?,
    val endDateStatus: LandmarkEndDateStatus?,
    val endsOn: LocalDate?,
    val lightingStatus: LandmarkLightingStatus?,
    val lightsOnAt: LocalTime?,
    val lightsOffAt: LocalTime?,
) {
    fun isMet(): Boolean {
        val common = !regionLabel.isNullOrBlank() && latitude != null && longitude != null && sourceCount > 0
        if (!common || kind != FestivalKind.TREE) return common
        return placeType != null &&
            (placeType != LandmarkPlaceType.STORE || storeType != null) &&
            endDateStatus != null &&
            (endDateStatus != LandmarkEndDateStatus.CONFIRMED || endsOn != null) &&
            lightingStatus != null &&
            (lightingStatus != LandmarkLightingStatus.CONFIRMED || (lightsOnAt != null && lightsOffAt != null))
    }
}
