package com.peakda.server.domain.sunrise.application

import java.time.LocalDate

/** 새해 기준일과 새해 첫 해가 빠른 순의 일출 명소. */
data class SunriseSpotListView(
    val newYearDate: LocalDate,
    val spots: List<SunriseSpotView>,
)
