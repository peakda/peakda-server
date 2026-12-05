package com.peakda.server.domain.sunrise.presentation

import com.peakda.server.domain.sunrise.application.SunriseSpotService
import com.peakda.server.domain.sunrise.application.SunriseSpotListView
import com.peakda.server.domain.sunrise.application.SunriseSpotView
import com.peakda.server.domain.weather.application.WeatherSky
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import java.time.Instant
import java.time.LocalDate

/** 이벤트 페이지가 읽는 응답 필드 이름을 고정한다. */
class SunriseSpotControllerTest {
    private val service = mock(SunriseSpotService::class.java)
    private val mvc = MockMvcBuilders.standaloneSetup(SunriseSpotController(service)).build()

    @Test
    fun `일출 명소 목록은 새해 기준일과 명소별 일출 시각·하늘을 준다`() {
        `when`(service.list()).thenReturn(
            SunriseSpotListView(
                newYearDate = LocalDate.of(2027, 1, 1),
                spots = listOf(
                    SunriseSpotView(
                        id = 512,
                        name = "정동진 해맞이",
                        venue = "정동진 해변",
                        latitude = 37.6905,
                        longitude = 129.0345,
                        startsOn = LocalDate.of(2026, 12, 31),
                        endsOn = LocalDate.of(2027, 1, 1),
                        newYearSunriseAt = Instant.parse("2026-12-31T22:39:00Z"),
                        todaySunriseAt = Instant.parse("2026-12-19T22:31:00Z"),
                        newYearSky = WeatherSky.CLEAR,
                    ),
                ),
            ),
        )

        mvc.perform(get("/api/sunrise/spots").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.newYearDate").exists())
            .andExpect(jsonPath("$.data.spots[0].id").value(512))
            .andExpect(jsonPath("$.data.spots[0].name").value("정동진 해맞이"))
            .andExpect(jsonPath("$.data.spots[0].venue").value("정동진 해변"))
            .andExpect(jsonPath("$.data.spots[0].latitude").value(37.6905))
            .andExpect(jsonPath("$.data.spots[0].longitude").value(129.0345))
            .andExpect(jsonPath("$.data.spots[0].startsOn").exists())
            .andExpect(jsonPath("$.data.spots[0].endsOn").exists())
            .andExpect(jsonPath("$.data.spots[0].newYearSunriseAt").exists())
            .andExpect(jsonPath("$.data.spots[0].todaySunriseAt").exists())
            .andExpect(jsonPath("$.data.spots[0].newYearSky").value("CLEAR"))
    }
}
