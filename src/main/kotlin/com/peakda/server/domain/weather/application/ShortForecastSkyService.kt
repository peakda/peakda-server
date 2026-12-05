package com.peakda.server.domain.weather.application

import com.peakda.server.domain.weather.repository.WeatherShortForecastRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** 단기예보에서 격자·시각 한 지점의 하늘 상태를 읽는다. */
@Service
class ShortForecastSkyService(
    private val repository: WeatherShortForecastRepository,
) {
    /**
     * [date] 의 각 지점 하늘. 강수(PTY)가 있으면 강수 형태를, 없으면 하늘상태(SKY)를 쓴다.
     * 예보가 아직 없는 지점(단기예보 범위 밖이거나 수집하지 않는 격자)은 결과에서 빠진다.
     */
    @Transactional(readOnly = true)
    fun skyAt(date: LocalDate, points: Collection<ForecastGridHour>): Map<ForecastGridHour, WeatherSky> {
        if (points.isEmpty()) return emptyMap()
        val rows = repository.findByGridXInAndGridYInAndForecastDateAndForecastTimeInAndForecastCategoryIn(
            gridXs = points.mapTo(HashSet()) { it.gridX },
            gridYs = points.mapTo(HashSet()) { it.gridY },
            forecastDate = date.format(DateTimeFormatter.BASIC_ISO_DATE),
            forecastTimes = points.mapTo(HashSet()) { forecastTime(it.hour) },
            forecastCategories = CATEGORIES,
        )
        val values = rows.associate { (Triple(it.gridX, it.gridY, it.forecastTime) to it.forecastCategory) to it.forecastValue }
        return points.mapNotNull { point ->
            val key = Triple(point.gridX, point.gridY, forecastTime(point.hour))
            val precipitation = values[key to PTY]?.let(WeatherSky::fromPrecipitationCode)
            val sky = precipitation ?: values[key to SKY]?.let(WeatherSky::fromShortSkyCode)
            sky?.let { point to it }
        }.toMap()
    }

    private fun forecastTime(hour: Int): String = "%02d00".format(hour)

    companion object {
        private const val PTY = "PTY"
        private const val SKY = "SKY"
        private val CATEGORIES = listOf(PTY, SKY)
    }
}
