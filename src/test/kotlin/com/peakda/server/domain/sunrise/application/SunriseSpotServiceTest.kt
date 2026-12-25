package com.peakda.server.domain.sunrise.application

import com.peakda.server.domain.festival.application.FestivalExposure
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.repository.FestivalRepository
import com.peakda.server.domain.weather.application.ForecastGridHour
import com.peakda.server.domain.weather.application.ShortForecastSkyService
import com.peakda.server.domain.weather.application.WeatherSky
import com.peakda.server.domain.weather.repository.WeatherShortForecastRepository
import com.peakda.server.infrastructure.external.kma.GridConverter
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.test.util.ReflectionTestUtils
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class SunriseSpotServiceTest {
    private val repository = mock(FestivalRepository::class.java)
    private val skyService = RecordingSkyService()
    private val gridConverter = GridConverter()
    private val service = SunriseSpotService(repository, skyService, gridConverter, DECEMBER)

    @Test
    fun `좌표 있는 일출 명소를 기간과 관계없이 새해 첫 해가 빠른 순으로 주고 새해 기준일을 함께 준다`() {
        `when`(repository.findExposedWithCoordinates(FestivalKind.SUNRISE, FestivalExposure.PUBLIC)).thenReturn(
            listOf(
                spot(1, "서울 해맞이", 37.5665, 126.9780),
                spot(2, "독도 해맞이", 37.2417, 131.8650),
                spot(3, "정동진 해맞이", 37.6905, 129.0345),
            ),
        )

        val result = service.list()

        assertThat(result.newYearDate).isEqualTo(LocalDate.of(2027, 1, 1))
        assertThat(result.spots.map { it.id }).containsExactly(2, 3, 1)
        val first = result.spots.first()
        assertThat(first.newYearSunriseAt).isEqualTo(SunriseCalculator.sunrise(LocalDate.of(2027, 1, 1), 37.2417, 131.8650))
        assertThat(first.todaySunriseAt).isEqualTo(SunriseCalculator.sunrise(TODAY, 37.2417, 131.8650))
        assertThat(first.startsOn).isNull()
        assertThat(first.endsOn).isNull()
    }

    @Test
    fun `새해 첫 해 무렵 하늘은 그 명소 격자의 일출 시각에 가까운 정시 예보로 채우고 없으면 null 이다`() {
        `when`(repository.findExposedWithCoordinates(FestivalKind.SUNRISE, FestivalExposure.PUBLIC)).thenReturn(
            listOf(spot(3, "정동진 해맞이", 37.6905, 129.0345), spot(1, "서울 해맞이", 37.5665, 126.9780)),
        )
        val jeongdongjin = gridConverter.toGrid(37.6905, 129.0345)
        // 정동진 새해 일출은 07:39 무렵이라 08시 예보를 본다.
        skyService.skies = mapOf(ForecastGridHour(jeongdongjin.nx, jeongdongjin.ny, 8) to WeatherSky.PARTLY_CLOUDY)

        val result = service.list()

        assertThat(skyService.requestedDate).isEqualTo(LocalDate.of(2027, 1, 1))
        assertThat(result.spots.associate { it.id to it.newYearSky })
            .containsExactlyInAnyOrderEntriesOf(mapOf(3L to WeatherSky.PARTLY_CLOUDY, 1L to null))
    }

    @Test
    fun `예보 수집 격자는 같은 격자를 한 번만 준다`() {
        `when`(repository.findByKindAndLatitudeIsNotNullAndLongitudeIsNotNull(FestivalKind.SUNRISE)).thenReturn(
            listOf(
                spot(1, "정동진 해맞이", 37.6905, 129.0345),
                spot(2, "정동진 해맞이 2", 37.6906, 129.0346),
                spot(3, "서울 해맞이", 37.5665, 126.9780),
            ),
        )

        assertThat(service.forecastGrids()).containsExactly(
            gridConverter.toGrid(37.6905, 129.0345),
            gridConverter.toGrid(37.5665, 126.9780),
        )
    }

    @Test
    fun `새해 기준일은 1월 1일 당일에는 그날, 그 밖에는 다음 해 1월 1일이다`() {
        assertThat(SunriseSpotService.newYearOf(LocalDate.of(2026, 12, 15))).isEqualTo(LocalDate.of(2027, 1, 1))
        assertThat(SunriseSpotService.newYearOf(LocalDate.of(2026, 12, 31))).isEqualTo(LocalDate.of(2027, 1, 1))
        assertThat(SunriseSpotService.newYearOf(LocalDate.of(2027, 1, 1))).isEqualTo(LocalDate.of(2027, 1, 1))
        assertThat(SunriseSpotService.newYearOf(LocalDate.of(2027, 1, 2))).isEqualTo(LocalDate.of(2028, 1, 1))
    }

    private fun spot(id: Long, name: String, lat: Double, lng: Double) = Festival(
        name = name,
        venue = "$name 장소",
        startDate = "2026-12-31",
        endDate = "2027-01-01",
        startsOn = LocalDate.of(2026, 12, 31),
        endsOn = LocalDate.of(2027, 1, 1),
        latitude = lat,
        longitude = lng,
        kind = FestivalKind.SUNRISE,
    ).also { ReflectionTestUtils.setField(it, "id", id) }

    private class RecordingSkyService : ShortForecastSkyService(mock(WeatherShortForecastRepository::class.java)) {
        var skies: Map<ForecastGridHour, WeatherSky> = emptyMap()
        var requestedDate: LocalDate? = null
        override fun skyAt(date: LocalDate, points: Collection<ForecastGridHour>): Map<ForecastGridHour, WeatherSky> {
            requestedDate = date
            return skies.filterKeys { it in points }
        }
    }

    companion object {
        private val KST = ZoneId.of("Asia/Seoul")
        private val TODAY = LocalDate.of(2026, 12, 20)
        private val DECEMBER = Clock.fixed(Instant.parse("2026-12-20T03:00:00Z"), KST)
    }
}
