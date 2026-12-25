package com.peakda.server.domain.festival.landmark.application


data class LandmarkTourApiPrefillView(
    val contentId: String,
    val name: String,
    val roadAddress: String?,
    val latitude: Double?,
    val longitude: Double?,
    val operatingHours: String?,
    val closedDays: String?,
    val admissionFee: String?,
    val parking: String?,
)
