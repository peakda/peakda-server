package com.peakda.server.domain.festival.landmark.application

import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.weather.application.WeatherSky
import java.time.Instant
import java.time.LocalDate

data class LandmarkTimingView(
    val festivalId: Long,
    val kind: FestivalKind,
    val date: LocalDate,
    val closed: Boolean,
    val dateRule: LandmarkDetailView.DateRule?,
    val sunrise: Sunrise?,
    val lighting: Lighting?,
) {
    data class Sunrise(
        val sunriseAt: Instant?,
        val civilDawnAt: Instant?,
        val dawnSky: WeatherSky?,
        val dawnSkyAvailableFrom: LocalDate?,
    )

    data class Lighting(
        val sunsetAt: Instant?,
        val civilDuskAt: Instant?,
        val lightsOnAt: Instant?,
        val lightsOffAt: Instant?,
    )
}
