package com.peakda.server.domain.sunrise.presentation.response

import com.peakda.server.domain.sunrise.application.SunriseSpotView
import com.peakda.server.domain.weather.application.WeatherSky
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.time.LocalDate

@Schema(description = "일출 명소")
data class SunriseSpotResponse(
    @field:Schema(description = "피크다 일출 명소 id (축제 상세 /api/festivals/{id} 와 같은 id)", example = "512")
    val id: Long,
    @field:Schema(description = "명소 이름", example = "정동진 해맞이")
    val name: String,
    @field:Schema(description = "장소", example = "강릉 정동진 해변")
    val venue: String,
    @field:Schema(description = "위도", example = "37.6905")
    val latitude: Double,
    @field:Schema(description = "경도", example = "129.0345")
    val longitude: Double,
    @field:Schema(description = "운영 시작일", example = "2026-12-31", nullable = true)
    val startsOn: LocalDate?,
    @field:Schema(description = "운영 종료일", example = "2027-01-01", nullable = true)
    val endsOn: LocalDate?,
    @field:Schema(
        description = "새해 첫 해 시각 (해수면 기준 계산값, 분 단위). 해가 뜨지 않는 좌표면 null",
        example = "2026-12-31T22:39:00Z",
        nullable = true,
    )
    val newYearSunriseAt: Instant?,
    @field:Schema(description = "오늘 일출 시각 (해수면 기준 계산값, 분 단위)", example = "2026-12-04T22:20:00Z", nullable = true)
    val todaySunriseAt: Instant?,
    @field:Schema(
        description = "새해 첫 해 무렵 하늘 (단기예보). 단기예보 범위(약 3일) 밖이면 null",
        example = "CLEAR",
        nullable = true,
    )
    val newYearSky: WeatherSky?,
) {
    companion object {
        fun from(view: SunriseSpotView): SunriseSpotResponse = SunriseSpotResponse(
            id = view.id,
            name = view.name,
            venue = view.venue,
            latitude = view.latitude,
            longitude = view.longitude,
            startsOn = view.startsOn,
            endsOn = view.endsOn,
            newYearSunriseAt = view.newYearSunriseAt,
            todaySunriseAt = view.todaySunriseAt,
            newYearSky = view.newYearSky,
        )
    }
}
