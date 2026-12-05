package com.peakda.server.infrastructure.scheduler.kma

import com.peakda.server.domain.festival.repository.FestivalRepository
import com.peakda.server.domain.sunrise.application.SunriseSpotService
import com.peakda.server.domain.weather.application.AttractionForecastAreaMappingService
import com.peakda.server.domain.weather.application.ShortForecastSkyService
import com.peakda.server.domain.weather.application.WeatherShortForecastSyncService
import com.peakda.server.domain.weather.repository.AttractionForecastAreaRepository
import com.peakda.server.domain.weather.repository.ForecastGrid
import com.peakda.server.domain.weather.repository.WeatherShortForecastRepository
import com.peakda.server.infrastructure.external.kma.GridConverter
import com.peakda.server.infrastructure.external.kma.GridCoordinate
import com.peakda.server.infrastructure.external.kma.vilagefcst.VilageFcstClient
import com.peakda.server.infrastructure.external.kma.vilagefcst.response.VilageFcstItem
import com.peakda.server.infrastructure.scheduler.SchedulerProperties
import com.peakda.server.infrastructure.scheduler.kmaFixture
import com.peakda.server.infrastructure.scheduler.testErrorDecoder
import com.peakda.server.infrastructure.scheduler.testJobLogger
import com.peakda.server.infrastructure.scheduler.testObjectMapper
import com.peakda.server.infrastructure.scheduler.testResilience
import org.assertj.core.api.Assertions.assertThat
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.startsWith
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.springframework.http.MediaType
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import java.time.LocalDateTime

class VilageFcstSyncJobTest {
    private val fixture = kmaFixture("https://example.test/vilage", "VilageFcstInfoService") {
        VilageFcstClient(it, testObjectMapper, testErrorDecoder, testResilience)
    }
    private val syncService = RecordingShortFcstSync()
    private val noAttractionGrids = StubForecastAreas(emptyList())
    private val noSunriseGrids = StubSunriseSpots(emptyList())

    @Test
    fun `run 시 grid 별로 getVilageFcst를 호출해 sync service에 페이지를 전달한다`() {
        fixture.server.expect(
            requestTo(startsWith("https://example.test/vilage/getVilageFcst?numOfRows=1000&pageNo=1&base_date=")),
        ).andRespond(withSuccess(SUCCESS_JSON, MediaType.APPLICATION_JSON))

        val job = VilageFcstSyncJob(fixture.client, syncService, noAttractionGrids, noSunriseGrids, enabled(true), testJobLogger())
        job.run()

        fixture.server.verify()
        assertThat(syncService.pages.flatten()).extracting<String> { it.category }.containsExactly("T1H")
    }

    @Test
    fun `enabled=false 이면 client와 sync service 모두 호출하지 않는다`() {
        val job = VilageFcstSyncJob(fixture.client, syncService, noAttractionGrids, noSunriseGrids, enabled(false), testJobLogger())

        job.run()

        fixture.server.verify()
        assertThat(syncService.pages).isEmpty()
    }

    @Test
    fun `설정 격자에 계절 명소 격자를 중복 없이 상한만큼 더해 수집한다`() {
        fixture.server.expect(requestTo(gridUri(60, 127)))
            .andRespond(withSuccess(SUCCESS_JSON, MediaType.APPLICATION_JSON))
        fixture.server.expect(requestTo(gridUri(91, 106)))
            .andRespond(withSuccess(SUCCESS_JSON, MediaType.APPLICATION_JSON))
        val areas = StubForecastAreas(listOf(ForecastGrid(60, 127, 9), ForecastGrid(91, 106, 4), ForecastGrid(52, 38, 1)))

        val job = VilageFcstSyncJob(fixture.client, syncService, areas, noSunriseGrids, enabled(true, maxAttractionGrids = 2), testJobLogger())
        job.run()

        fixture.server.verify()
        assertThat(areas.requestedLimit).isEqualTo(2)
    }

    @Test
    fun `일출 명소 격자는 상한과 상관없이 중복 없이 계절 명소 격자보다 먼저 더한다`() {
        listOf(60 to 127, 92 to 131, 97 to 74, 91 to 106).forEach { (nx, ny) ->
            fixture.server.expect(requestTo(gridUri(nx, ny)))
                .andRespond(withSuccess(SUCCESS_JSON, MediaType.APPLICATION_JSON))
        }
        val sunrise = StubSunriseSpots(listOf(GridCoordinate(92, 131), GridCoordinate(60, 127), GridCoordinate(97, 74)))
        val areas = StubForecastAreas(listOf(ForecastGrid(92, 131, 9), ForecastGrid(91, 106, 4)))

        val job = VilageFcstSyncJob(fixture.client, syncService, areas, sunrise, enabled(true, maxAttractionGrids = 2), testJobLogger())
        job.run()

        fixture.server.verify()
    }

    @Test
    fun `03시 15분 이후 기준시각은 같은 날 0200 이다`() {
        val base = VilageFcstSyncJob.resolveLatestVilageBase(LocalDateTime.of(2026, 5, 12, 3, 15))

        assertThat(base).isEqualTo(LocalDateTime.of(2026, 5, 12, 2, 0))
    }

    @Test
    fun `06시 15분 이후 기준시각은 같은 날 0500 이다`() {
        val base = VilageFcstSyncJob.resolveLatestVilageBase(LocalDateTime.of(2026, 5, 12, 6, 15))

        assertThat(base).isEqualTo(LocalDateTime.of(2026, 5, 12, 5, 0))
    }

    @Test
    fun `00시 15분 이후 기준시각은 전날 2300 이다`() {
        val base = VilageFcstSyncJob.resolveLatestVilageBase(LocalDateTime.of(2026, 5, 12, 0, 15))

        assertThat(base).isEqualTo(LocalDateTime.of(2026, 5, 11, 23, 0))
    }

    private fun gridUri(nx: Int, ny: Int) = allOf(
        startsWith("https://example.test/vilage/getVilageFcst?numOfRows=1000&pageNo=1&base_date="),
        containsString("&nx=$nx&ny=$ny"),
    )

    private fun enabled(jobEnabled: Boolean, maxAttractionGrids: Int = 300) = SchedulerProperties(
        enabled = true,
        kma = SchedulerProperties.KmaSchedulerProps(
            vilageFcst = SchedulerProperties.VilageFcstJobProps(
                cron = "* * * * * *",
                enabled = jobEnabled,
                grids = listOf(SchedulerProperties.VilageFcstJobProps.Grid("서울", 60, 127)),
                maxAttractionGrids = maxAttractionGrids,
            ),
        ),
    )

    private class RecordingShortFcstSync :
        WeatherShortForecastSyncService(Mockito.mock(WeatherShortForecastRepository::class.java)) {
        val pages = mutableListOf<List<VilageFcstItem>>()
        override fun upsertPage(items: List<VilageFcstItem>): Int {
            pages += items.toList(); return items.size
        }
    }

    /** 상한을 적용해 앞에서부터 잘라 준다 — 실제 쿼리의 LIMIT 와 같다. */
    private class StubForecastAreas(private val grids: List<ForecastGrid>) :
        AttractionForecastAreaMappingService(Mockito.mock(AttractionForecastAreaRepository::class.java), GridConverter()) {
        var requestedLimit: Int? = null
        override fun findCollectionGrids(limit: Int): List<ForecastGrid> {
            requestedLimit = limit
            return grids.take(limit)
        }
    }

    private class StubSunriseSpots(private val grids: List<GridCoordinate>) : SunriseSpotService(
        Mockito.mock(FestivalRepository::class.java),
        Mockito.mock(ShortForecastSkyService::class.java),
        GridConverter(),
    ) {
        override fun forecastGrids(): List<GridCoordinate> = grids
    }

    companion object {
        private val SUCCESS_JSON = """
            { "response": { "header": { "resultCode": "00", "resultMsg": "NORMAL_SERVICE" },
              "body": { "items": { "item": [
                { "baseDate": "20260512", "baseTime": "0500", "category": "T1H",
                  "fcstDate": "20260512", "fcstTime": "0600", "fcstValue": "10", "nx": 60, "ny": 127 }
              ] }, "totalCount": 1 } } }
        """.trimIndent()
    }
}
