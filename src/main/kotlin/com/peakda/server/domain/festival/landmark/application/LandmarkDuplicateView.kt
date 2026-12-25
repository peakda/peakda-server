package com.peakda.server.domain.festival.landmark.application

import com.peakda.server.domain.festival.entity.FestivalKind

data class LandmarkDuplicateView(
    val festivalId: Long,
    val kind: FestivalKind,
    val name: String,
    val distanceMeters: Int,
)
