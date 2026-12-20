package com.peakda.server.domain.festival.landmark.repository

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

interface FestivalLandmarkSearch {
    fun findAdminLandmarks(condition: LandmarkAdminSearchCondition, pageable: Pageable): Page<LandmarkAdminRow>

    fun countAdminLandmarks(condition: LandmarkAdminSearchCondition): Long
}
