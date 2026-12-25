package com.peakda.server.domain.weather.application

import com.peakda.server.domain.weather.entity.WeatherMidForecast
import com.peakda.server.domain.weather.repository.WeatherMidForecastRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** 최신 중기예보에서 한 구역의 오전 하늘 상태를 읽는다. */
@Service
class MidForecastSkyService(
    private val repository: WeatherMidForecastRepository,
) {
    /** [date] 오전 하늘. 오전·오후를 나누지 않는 날(발표 8일 뒤부터)은 하루 하늘이다. 예보가 없으면 null. */
    @Transactional(readOnly = true)
    fun morningSky(regionCode: String, date: LocalDate): WeatherSky? {
        val forecast = repository.findFirstByRegionCodeOrderByAnnounceTimeDesc(regionCode) ?: return null
        val announcedOn = LocalDate.parse(forecast.announceTime.take(DATE_LENGTH), DateTimeFormatter.BASIC_ISO_DATE)
        return WeatherSky.fromMidForecastText(forecast.morningWeather(ChronoUnit.DAYS.between(announcedOn, date)))
    }

    private fun WeatherMidForecast.morningWeather(daysAfterAnnounced: Long): String? = when (daysAfterAnnounced) {
        3L -> weatherDay3Am
        4L -> weatherDay4Am
        5L -> weatherDay5Am
        6L -> weatherDay6Am
        7L -> weatherDay7Am
        8L -> weatherDay8
        9L -> weatherDay9
        10L -> weatherDay10
        else -> null
    }

    companion object {
        private const val DATE_LENGTH = 8
    }
}
