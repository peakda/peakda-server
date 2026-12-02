package com.peakda.server.domain.collection.entity

/** 계절 도감 칸을 묶는 계절. 화면(SCR-024j)의 봄·여름·가을·겨울 구역 순서다. */
enum class CollectionSeason(
    val displayName: String,
) {
    SPRING("봄"),
    SUMMER("여름"),
    AUTUMN("가을"),
    WINTER("겨울"),
}
