package com.peakda.server.domain.festival.application

import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.repository.FestivalExposureCondition

/** 앱 공개 조회에 내보낼 축제·명소 기준. 트리·일출 명소는 관리자가 공개한 것만 내보내고 축제는 그대로 내보낸다. */
object FestivalExposure {
    val PUBLIC = FestivalExposureCondition(
        publishRequiredKinds = FestivalKind.LANDMARKS,
        publishedStatus = FestivalEditorialStatus.PUBLISHED,
        undecidedEndKinds = FestivalKind.UNDECIDED_END,
        openEndedKinds = FestivalKind.OPEN_ENDED,
    )

    fun isPublic(kind: FestivalKind, hasPublishedEditorial: Boolean): Boolean =
        kind !in PUBLIC.publishRequiredKinds || hasPublishedEditorial
}

val Festival.hasUndecidedEnd: Boolean
    get() = endsOn == null && kind in FestivalKind.UNDECIDED_END
