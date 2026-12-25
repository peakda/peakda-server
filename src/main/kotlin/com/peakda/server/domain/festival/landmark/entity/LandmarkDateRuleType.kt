package com.peakda.server.domain.festival.landmark.entity

/** 선언 순서가 같은 날 여러 예외가 겹칠 때 먼저 보여 줄 우선순위다. */
enum class LandmarkDateRuleType {
    ENTRY_RESTRICTED,
    RESERVATION_REQUIRED,
    CLOSED,
    HOURS_CHANGED,
    CROWDED,
    FREE_ADMISSION,
}
