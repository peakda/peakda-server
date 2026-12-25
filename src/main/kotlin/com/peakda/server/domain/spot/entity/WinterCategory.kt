package com.peakda.server.domain.spot.entity

enum class WinterCategory(val bloomInputRequired: Boolean) {
    TREE(false),
    SNOW(false),
    SUNRISE(false),
    // 동백처럼 꽃을 보러 가는 겨울 명소가 섞여 있어 개화 기록을 계속 받는다.
    WINTER(true),
}
