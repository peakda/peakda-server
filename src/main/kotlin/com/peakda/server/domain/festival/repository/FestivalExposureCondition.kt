package com.peakda.server.domain.festival.repository

import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind

/**
 * 공개 조회 조건. [publishRequiredKinds] 종류는 [publishedStatus] 에디토리얼이 있는 행만 고른다.
 * [undecidedEndKinds] 종류는 종료일이 비면 끝나지 않은 것으로 보고, [openEndedKinds] 종류는 끝나는 날이 없다.
 */
data class FestivalExposureCondition(
    val publishRequiredKinds: Collection<FestivalKind>,
    val publishedStatus: FestivalEditorialStatus,
    val undecidedEndKinds: Collection<FestivalKind>,
    val openEndedKinds: Collection<FestivalKind>,
)
