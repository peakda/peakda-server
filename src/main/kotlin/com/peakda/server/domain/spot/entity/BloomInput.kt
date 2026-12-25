package com.peakda.server.domain.spot.entity

/** 기록할 때 식물과 개화 상태를 어떻게 받을지. */
enum class BloomInput {
    /** 필수 입력 */
    REQUIRED,

    /** 선택 입력. 눈·트리·일출을 보러 가지만 꽃·단풍 명소이기도 하다. */
    OPTIONAL,

    /** 입력 없음 */
    NONE,
}
