package com.peakda.server.domain.spot.application

import com.peakda.server.domain.spot.entity.WinterCategory

data class WinterSpotView(
    val id: Long,
    val name: String,
    val address: String?,
    val latitude: Double,
    val longitude: Double,
    val imageUrl: String?,
    val categories: List<WinterCategory>,
)
