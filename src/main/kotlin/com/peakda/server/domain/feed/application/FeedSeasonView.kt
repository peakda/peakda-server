package com.peakda.server.domain.feed.application

import com.peakda.server.domain.collection.application.FlowerSeasonWindow
import com.peakda.server.domain.collection.entity.CollectionFlower
import java.time.LocalDate

/**
 * 꽃 필터의 이번 시즌 상태. [window] 가 null이면 평년 기간 데이터가 없는 꽃이라 [hasCurrentSeasonRecords] 도 null이다.
 */
data class FeedSeasonView(
    val flower: CollectionFlower,
    val today: LocalDate,
    val window: FlowerSeasonWindow?,
    val hasCurrentSeasonRecords: Boolean?,
) {
    val inSeason: Boolean
        get() = window?.let { today in it } ?: false
}
