package com.peakda.server.domain.collection.application

import com.peakda.server.common.page.PageResponse
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.spot.application.SpotRecordView

/**
 * 한 사용자의 한 해 꽃별 기록(SCR-024l·m). [records] 는 방문일 최신순 페이지이고,
 * [firstRecord] 는 그 해 가장 이른 방문 기록이다(헤더의 "첫 기록 03.28 · 진해 여좌천").
 */
data class CollectionFlowerRecordsView(
    val userId: Long,
    val flower: CollectionFlower,
    val year: Int,
    val years: List<Int>,
    val firstRecord: SpotRecordView?,
    val records: PageResponse<SpotRecordView>,
)
