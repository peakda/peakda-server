package com.peakda.server.domain.collection.application

import java.time.LocalDate

/** 한 꽃의 특정 해 시즌 기간(양 끝 포함). */
data class FlowerSeasonWindow(
    val start: LocalDate,
    val end: LocalDate,
) {
    operator fun contains(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(end)
}
