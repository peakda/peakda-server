package com.peakda.server.domain.festival.landmark.repository

import com.peakda.server.domain.festival.landmark.entity.FestivalLandmark
import org.springframework.data.jpa.repository.JpaRepository

interface FestivalLandmarkRepository : JpaRepository<FestivalLandmark, Long>, FestivalLandmarkSearch {
    fun findByFestivalId(festivalId: Long): FestivalLandmark?
}
