package com.peakda.server.domain.festival.landmark.repository

import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.landmark.entity.FestivalLandmark

data class LandmarkAdminRow(
    val festival: Festival,
    val landmark: FestivalLandmark?,
    val editorialStatus: FestivalEditorialStatus?,
)
