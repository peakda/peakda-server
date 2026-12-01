package com.peakda.server.domain.festival.application

import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import java.time.Instant

/** 관리자 에디토리얼 상세. [highlights] 는 노출 순서대로다. */
data class FestivalEditorialAdminView(
    val editorialId: Long,
    val festivalId: Long,
    val hook: String?,
    val periodNote: String?,
    val placeNote: String?,
    val admissionFee: String?,
    val admissionFeeNote: String?,
    val operatingHours: String?,
    val operatingHoursNote: String?,
    val caution: String?,
    val cautionNote: String?,
    val directionsTransit: String?,
    val directionsCar: String?,
    val heroImageKey: String?,
    val heroImagePreviewUrl: String?,
    val status: FestivalEditorialStatus,
    val publishedAt: Instant?,
    val pinnedAt: Instant?,
    val highlights: List<Highlight>,
) {
    data class Highlight(
        val sortOrder: Int,
        val title: String,
        val body: String,
    )
}
