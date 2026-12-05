package com.peakda.server.domain.sunrise.application

import com.peakda.server.domain.weather.application.WeatherSky
import java.time.Instant
import java.time.LocalDate

/** 일출 명소 한 곳과 계산한 일출 시각·새해 첫 해 무렵 하늘. */
data class SunriseSpotView(
    val id: Long,
    val name: String,
    val venue: String,
    val latitude: Double,
    val longitude: Double,
    val startsOn: LocalDate?,
    val endsOn: LocalDate?,
    val newYearSunriseAt: Instant?,
    val todaySunriseAt: Instant?,
    val newYearSky: WeatherSky?,
)
