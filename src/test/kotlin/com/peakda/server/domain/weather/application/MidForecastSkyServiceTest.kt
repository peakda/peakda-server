package com.peakda.server.domain.weather.application

import com.peakda.server.domain.weather.entity.WeatherMidForecast
import com.peakda.server.domain.weather.repository.WeatherMidForecastRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.time.LocalDate

class MidForecastSkyServiceTest {
    private val repository = mock(WeatherMidForecastRepository::class.java)
    private val service = MidForecastSkyService(repository)
    private val announcedOn = LocalDate.of(2026, 12, 20)

    @Test
    fun `발표일부터 센 날의 오전 하늘을 주고 8일 뒤부터는 하루 하늘을 준다`() {
        `when`(repository.findFirstByRegionCodeOrderByAnnounceTimeDesc("JEJU")).thenReturn(
            WeatherMidForecast(regionCode = "JEJU", announceTime = "202612200600").apply {
                weatherDay5Am = "맑음"
                weatherDay5Pm = "흐리고 비"
                weatherDay10 = "흐림"
            },
        )

        assertThat(service.morningSky("JEJU", announcedOn.plusDays(5))).isEqualTo(WeatherSky.CLEAR)
        assertThat(service.morningSky("JEJU", announcedOn.plusDays(10))).isEqualTo(WeatherSky.CLOUDY)
        assertThat(service.morningSky("JEJU", announcedOn.plusDays(6))).isNull()
        assertThat(service.morningSky("JEJU", announcedOn.plusDays(2))).isNull()
        assertThat(service.morningSky("JEJU", announcedOn.plusDays(11))).isNull()
    }

    @Test
    fun `구역의 예보가 없으면 null 이다`() {
        assertThat(service.morningSky("JEJU", announcedOn)).isNull()
    }
}
