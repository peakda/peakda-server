package com.peakda.server.domain.festival.landmark.application

import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalEditorial
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.entity.FestivalLandmark
import com.peakda.server.domain.festival.landmark.entity.LandmarkDateRule
import com.peakda.server.domain.festival.landmark.entity.LandmarkDateRuleType
import com.peakda.server.domain.festival.landmark.exception.LandmarkNotFoundException
import com.peakda.server.domain.festival.landmark.exception.LandmarkTimingDateInvalidException
import com.peakda.server.domain.festival.landmark.repository.FestivalLandmarkRepository
import com.peakda.server.domain.festival.landmark.repository.LandmarkDateRuleRepository
import com.peakda.server.domain.festival.repository.FestivalEditorialRepository
import com.peakda.server.domain.festival.repository.FestivalRepository
import com.peakda.server.domain.weather.application.ForecastGridHour
import com.peakda.server.domain.weather.application.MidForecastSkyService
import com.peakda.server.domain.weather.application.ShortForecastSkyService
import com.peakda.server.domain.weather.application.WeatherSky
import com.peakda.server.infrastructure.external.kma.GridConverter
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.Optional

class LandmarkTimingServiceTest {
    private val festivalRepository = mock(FestivalRepository::class.java)
    private val editorialRepository = mock(FestivalEditorialRepository::class.java)
    private val landmarkRepository = mock(FestivalLandmarkRepository::class.java)
    private val dateRuleRepository = mock(LandmarkDateRuleRepository::class.java)
    private val shortForecastSkyService = mock(ShortForecastSkyService::class.java)
    private val midForecastSkyService = mock(MidForecastSkyService::class.java)
    private val gridConverter = GridConverter()

    @Test
    fun `일출은 해 뜨는 시각과 여명을 주고 점등은 비운다`() {
        stubLandmark(FestivalKind.SUNRISE)

        val view = service().timing(ID, LocalDate.of(2027, 1, 1))

        assertThat(view.kind).isEqualTo(FestivalKind.SUNRISE)
        assertThat(view.sunrise?.sunriseAt).isEqualTo(kst("2027-01-01T07:36"))
        assertThat(view.sunrise?.civilDawnAt).isEqualTo(kst("2027-01-01T07:09"))
        assertThat(view.lighting).isNull()
        assertThat(view.closed).isFalse()
        assertThat(view.dateRule).isNull()
    }

    @Test
    fun `날짜를 비우면 일출은 오늘 해가 뜨기 전에만 오늘이고 뜬 뒤에는 내일이다`() {
        stubLandmark(FestivalKind.SUNRISE)

        assertThat(service(now = "2026-12-20T05:00").timing(ID, null).date).isEqualTo(TODAY)
        assertThat(service(now = "2026-12-20T09:00").timing(ID, null).date).isEqualTo(TODAY.plusDays(1))
    }

    @Test
    fun `날짜를 비우면 트리는 오늘이다`() {
        stubLandmark(FestivalKind.TREE)

        assertThat(service().timing(ID, null).date).isEqualTo(TODAY)
    }

    @Test
    fun `오늘부터 365일 뒤까지만 볼 수 있다`() {
        stubLandmark(FestivalKind.SUNRISE)
        val service = service()

        assertThat(service.timing(ID, TODAY).date).isEqualTo(TODAY)
        assertThat(service.timing(ID, TODAY.plusDays(365)).date).isEqualTo(TODAY.plusDays(365))
        listOf(TODAY.minusDays(1), TODAY.plusDays(366)).forEach {
            assertThatThrownBy { service.timing(ID, it) }.isInstanceOf(LandmarkTimingDateInvalidException::class.java)
        }
    }

    @Test
    fun `새벽 하늘은 일출 시각대 단기예보를 먼저 쓴다`() {
        stubLandmark(FestivalKind.SUNRISE)
        val date = TODAY.plusDays(2)
        // 이날 성산 일출은 07:32 무렵이라 08시 예보를 본다.
        val point = points(8).first()
        `when`(shortForecastSkyService.skyAt(date, points(8))).thenReturn(
            mapOf(point to WeatherSky.CLEAR, point.copy(hour = 9) to WeatherSky.RAIN),
        )

        val sunrise = service().timing(ID, date).sunrise

        assertThat(sunrise?.dawnSky).isEqualTo(WeatherSky.CLEAR)
        assertThat(sunrise?.dawnSkyAvailableFrom).isNull()
        verifyNoInteractions(midForecastSkyService)
    }

    @Test
    fun `일출 시각대 예보가 없는 3시간 간격 날은 한 시간 옆 예보를 쓴다`() {
        stubLandmark(FestivalKind.SUNRISE)
        val date = TODAY.plusDays(4)
        `when`(shortForecastSkyService.skyAt(date, points(8))).thenReturn(mapOf(points(8).last() to WeatherSky.CLOUDY))

        assertThat(service().timing(ID, date).sunrise?.dawnSky).isEqualTo(WeatherSky.CLOUDY)
        verifyNoInteractions(midForecastSkyService)
    }

    @Test
    fun `예보가 열리는 첫날 아직 예보를 받지 못했으면 볼 수 있는 첫날을 그대로 준다`() {
        stubLandmark(FestivalKind.SUNRISE)

        val firstDay = service().timing(ID, TODAY.plusDays(10)).sunrise
        val later = service().timing(ID, TODAY.plusDays(9)).sunrise

        assertThat(firstDay?.dawnSky).isNull()
        assertThat(firstDay?.dawnSkyAvailableFrom).isEqualTo(TODAY)
        assertThat(later?.dawnSkyAvailableFrom).isNull()
    }

    @Test
    fun `단기예보가 없는 날은 주소 구역의 중기예보 오전 하늘을 쓴다`() {
        val date = TODAY.plusDays(10)
        `when`(midForecastSkyService.morningSky("JEJU", date)).thenReturn(WeatherSky.CLOUDY)

        stubLandmark(FestivalKind.SUNRISE, roadAddress = "제주특별자치도 서귀포시 성산읍")
        assertThat(service().timing(ID, date).sunrise?.dawnSky).isEqualTo(WeatherSky.CLOUDY)

        stubLandmark(FestivalKind.SUNRISE, roadAddress = null, landmark = FestivalLandmark(ID, regionLabel = "제주 서귀포시"))
        assertThat(service().timing(ID, date).sunrise?.dawnSky).isEqualTo(WeatherSky.CLOUDY)
    }

    @Test
    fun `10일보다 먼 날은 예보를 조회하지 않고 예보를 볼 수 있는 첫날을 준다`() {
        stubLandmark(FestivalKind.SUNRISE)

        val sunrise = service().timing(ID, LocalDate.of(2027, 1, 1)).sunrise

        assertThat(sunrise?.dawnSky).isNull()
        assertThat(sunrise?.dawnSkyAvailableFrom).isEqualTo(LocalDate.of(2026, 12, 22))
        verifyNoInteractions(shortForecastSkyService, midForecastSkyService)
    }

    @Test
    fun `트리는 일몰과 점등을 주고 자정을 넘긴 소등은 다음 날로 준다`() {
        stubLandmark(
            FestivalKind.TREE,
            landmark = FestivalLandmark(ID, lightsOnAt = LocalTime.of(17, 0), lightsOffAt = LocalTime.of(23, 0)),
        )
        val sameDay = service().timing(ID, TODAY).lighting
        stubLandmark(
            FestivalKind.TREE,
            landmark = FestivalLandmark(ID, lightsOnAt = LocalTime.of(17, 0), lightsOffAt = LocalTime.MIDNIGHT),
        )
        val nextDay = service().timing(ID, TODAY)

        assertThat(sameDay?.sunsetAt).isBetween(kst("2026-12-20T17:26"), kst("2026-12-20T17:29"))
        assertThat(sameDay?.civilDuskAt).isAfter(sameDay?.sunsetAt)
        assertThat(sameDay?.lightsOnAt).isEqualTo(kst("2026-12-20T17:00"))
        assertThat(sameDay?.lightsOffAt).isEqualTo(kst("2026-12-20T23:00"))
        assertThat(nextDay.lighting?.lightsOffAt).isEqualTo(kst("2026-12-21T00:00"))
        assertThat(nextDay.sunrise).isNull()
    }

    @Test
    fun `점등 시각이 없으면 점등만 비운다`() {
        stubLandmark(FestivalKind.TREE, landmark = null)

        val lighting = service().timing(ID, TODAY).lighting

        assertThat(lighting?.sunsetAt).isNotNull()
        assertThat(lighting?.lightsOnAt).isNull()
        assertThat(lighting?.lightsOffAt).isNull()
    }

    @Test
    fun `좌표가 없으면 해 시각과 하늘을 비우고 기본 날짜는 내일이다`() {
        stubLandmark(FestivalKind.SUNRISE, latitude = null)

        val view = service(now = "2026-12-20T05:00").timing(ID, null)

        assertThat(view.date).isEqualTo(TODAY.plusDays(1))
        assertThat(view.sunrise?.sunriseAt).isNull()
        assertThat(view.sunrise?.civilDawnAt).isNull()
        assertThat(view.sunrise?.dawnSky).isNull()
    }

    @Test
    fun `쉬는 요일이나 휴무 예외가 있는 날은 쉬는 날이다`() {
        stubLandmark(FestivalKind.TREE, landmark = FestivalLandmark(ID, closedWeekdays = setOf(DayOfWeek.TUESDAY)))
        val wednesday = LocalDate.of(2026, 12, 23)
        val thursday = LocalDate.of(2026, 12, 24)
        stubRules(thursday, rule(LandmarkDateRuleType.CLOSED, "휴무"))

        assertThat(service().timing(ID, LocalDate.of(2026, 12, 22)).closed).isTrue()
        assertThat(service().timing(ID, wednesday).closed).isFalse()
        assertThat(service().timing(ID, thursday).closed).isTrue()
    }

    @Test
    fun `날짜 예외가 겹치면 우선순위가 높은 한 건만 주되 휴무는 놓치지 않는다`() {
        stubLandmark(FestivalKind.SUNRISE)
        stubRules(
            TODAY,
            rule(LandmarkDateRuleType.CROWDED, "혼잡"),
            rule(LandmarkDateRuleType.CLOSED, "휴무"),
            rule(LandmarkDateRuleType.ENTRY_RESTRICTED, "입장 제한"),
            rule(LandmarkDateRuleType.ENTRY_RESTRICTED, "나중 입장 제한"),
        )

        val view = service().timing(ID, TODAY)

        assertThat(view.dateRule?.content).isEqualTo("입장 제한")
        assertThat(view.closed).isTrue()
    }

    @Test
    fun `없는 명소와 일반 축제와 공개하지 않은 명소는 찾을 수 없음 예외다`() {
        `when`(festivalRepository.findById(ID)).thenReturn(Optional.empty())
        assertNotFound()

        stubLandmark(FestivalKind.FESTIVAL)
        assertNotFound()

        listOf(FestivalKind.TREE, FestivalKind.SUNRISE).forEach { kind ->
            stubLandmark(kind, published = false)
            assertNotFound()
        }
    }

    private fun points(hour: Int): List<ForecastGridHour> {
        val grid = gridConverter.toGrid(LAT, LNG)
        return listOf(hour, hour - 1, hour + 1).map { ForecastGridHour(grid.nx, grid.ny, it) }
    }

    private fun assertNotFound() {
        assertThatThrownBy { service().timing(ID, TODAY) }.isInstanceOf(LandmarkNotFoundException::class.java)
    }

    private fun service(now: String = "2026-12-20T12:00") = LandmarkTimingService(
        festivalRepository,
        editorialRepository,
        landmarkRepository,
        dateRuleRepository,
        shortForecastSkyService,
        midForecastSkyService,
        gridConverter,
        Clock.fixed(kst(now), KST),
    )

    private fun stubLandmark(
        kind: FestivalKind,
        published: Boolean = true,
        latitude: Double? = LAT,
        roadAddress: String? = null,
        landmark: FestivalLandmark? = FestivalLandmark(ID),
    ) {
        val festival = Festival(
            name = "테스트 명소",
            venue = "관람 지점",
            startDate = "2026-12-01",
            kind = kind,
            latitude = latitude,
            longitude = LNG,
            roadAddress = roadAddress,
        )
        `when`(festivalRepository.findById(ID)).thenReturn(Optional.of(festival))
        `when`(editorialRepository.findByFestivalIdAndStatus(ID, FestivalEditorialStatus.PUBLISHED))
            .thenReturn(if (published) FestivalEditorial(festivalId = ID, status = FestivalEditorialStatus.PUBLISHED) else null)
        `when`(landmarkRepository.findByFestivalId(ID)).thenReturn(landmark)
    }

    private fun stubRules(date: LocalDate, vararg rules: LandmarkDateRule) {
        `when`(
            dateRuleRepository.findByFestivalIdAndStartsOnLessThanEqualAndEndsOnGreaterThanEqualOrderBySortOrderAsc(ID, date, date),
        ).thenReturn(rules.toList())
    }

    private fun rule(type: LandmarkDateRuleType, content: String) =
        LandmarkDateRule(festivalId = ID, sortOrder = 0, startsOn = TODAY, endsOn = TODAY, ruleType = type, content = content)

    companion object {
        private const val ID = 512L
        private const val LAT = 33.4581
        private const val LNG = 126.9425
        private val KST: ZoneId = ZoneId.of("Asia/Seoul")
        private val TODAY: LocalDate = LocalDate.of(2026, 12, 20)

        private fun kst(local: String): Instant = LocalDateTime.parse(local).atZone(KST).toInstant()
    }
}
