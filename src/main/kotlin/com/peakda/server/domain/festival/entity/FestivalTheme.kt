package com.peakda.server.domain.festival.entity

enum class FestivalTheme(val label: String?) {
    // 표시 문구는 축제 이름에서 찾은 꽃 이름이라 고정 문구가 없다.
    FLOWER(null),
    TREE("트리"),
    SUNRISE("일출"),
    LIGHT("빛"),
    SNOW("눈"),
    ICE("얼음"),
}
