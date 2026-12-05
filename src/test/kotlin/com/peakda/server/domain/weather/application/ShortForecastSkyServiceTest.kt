package com.peakda.server.domain.weather.application

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.weather.entity.WeatherShortForecast
import com.peakda.server.domain.weather.repository.WeatherShortForecastRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

/** 여러 격자·시각의 하늘을 한 번에 읽고, 요청하지 않은 격자 조합은 섞지 않는지 실제 PostgreSQL 로 확인한다. */
@Transactional
class ShortForecastSkyServiceTest : IntegrationTestSupport() {

    @Autowired lateinit var repository: WeatherShortForecastRepository
    @Autowired lateinit var service: ShortForecastSkyService

    @BeforeEach
    fun cleanUp() {
        repository.deleteAll()
    }

    @Test
    fun `강수가 있으면 강수 형태를, 없으면 하늘상태를 쓰고 예보가 없는 지점은 뺀다`() {
        repository.saveAllAndFlush(
            listOf(
                row(92, 131, "0800", "SKY", "1"),
                row(92, 131, "0800", "PTY", "0"),
                row(60, 127, "0800", "SKY", "4"),
                row(60, 127, "0800", "PTY", "3"),
                // 요청하지 않은 격자 조합(92,127)·다른 시각·다른 날짜는 섞이면 안 된다.
                row(92, 127, "0800", "SKY", "4"),
                row(92, 131, "0700", "SKY", "4"),
                row(92, 131, "0800", "SKY", "4", date = "20270102"),
            ),
        )
        val clear = ForecastGridHour(92, 131, 8)
        val snow = ForecastGridHour(60, 127, 8)
        val missing = ForecastGridHour(92, 127, 7)

        val result = service.skyAt(NEW_YEAR, listOf(clear, snow, missing))

        assertThat(result).containsExactlyInAnyOrderEntriesOf(mapOf(clear to WeatherSky.CLEAR, snow to WeatherSky.SNOW))
    }

    @Test
    fun `지점이 없으면 조회하지 않고 빈 결과다`() {
        assertThat(service.skyAt(NEW_YEAR, emptyList())).isEmpty()
    }

    private fun row(x: Int, y: Int, time: String, category: String, value: String, date: String = "20270101") =
        WeatherShortForecast(
            gridX = x,
            gridY = y,
            announceDate = "20261229",
            announceTime = "2300",
            forecastDate = date,
            forecastTime = time,
            forecastCategory = category,
            forecastValue = value,
        )

    companion object {
        private val NEW_YEAR = LocalDate.of(2027, 1, 1)
    }
}
