package com.peakda.server.domain.weather.application

/** 단기예보 격자와 그 날의 시각(0~23시). */
data class ForecastGridHour(
    val gridX: Int,
    val gridY: Int,
    val hour: Int,
)
