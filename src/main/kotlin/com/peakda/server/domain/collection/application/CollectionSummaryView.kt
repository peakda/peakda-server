package com.peakda.server.domain.collection.application

import com.peakda.server.domain.collection.entity.CollectionFlower

/** 한 사용자의 한 해 계절 도감. [collected] 는 그 해 방문 기록으로 채운 꽃이다. */
data class CollectionSummaryView(
    val userId: Long,
    val year: Int,
    val years: List<Int>,
    val collected: Set<CollectionFlower>,
)
