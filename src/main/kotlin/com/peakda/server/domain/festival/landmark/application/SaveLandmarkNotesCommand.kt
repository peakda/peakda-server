package com.peakda.server.domain.festival.landmark.application

/** null 은 저장된 값을 그대로 두고, 빈 문자열은 지운다. */
data class SaveLandmarkNotesCommand(
    val periodNote: String? = null,
    val placeNote: String? = null,
    val operatingHoursNote: String? = null,
    val admissionFeeNote: String? = null,
    val caution: String? = null,
    val cautionNote: String? = null,
    val directionsCar: String? = null,
)
