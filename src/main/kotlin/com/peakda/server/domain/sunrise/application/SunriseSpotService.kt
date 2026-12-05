package com.peakda.server.domain.sunrise.application

import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.repository.FestivalRepository
import com.peakda.server.domain.weather.application.ForecastGridHour
import com.peakda.server.domain.weather.application.ShortForecastSkyService
import com.peakda.server.infrastructure.external.kma.GridConverter
import com.peakda.server.infrastructure.external.kma.GridCoordinate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * 새해 일출 이벤트 페이지의 일출 명소 목록.
 *
 * 관리자가 일출 명소([FestivalKind.SUNRISE])로 등록한 곳 중 좌표가 있고 운영이 끝나지 않은 곳을 대상으로 한다
 * (앱 지도의 일출 핀과 같은 기준). 일출 시각은 [SunriseCalculator] 로 계산하고, 새해 첫 해 무렵 하늘은 단기예보로 채운다.
 */
@Service
class SunriseSpotService(
    private val festivalRepository: FestivalRepository,
    private val skyService: ShortForecastSkyService,
    private val gridConverter: GridConverter,
    private val clock: Clock = Clock.system(KST),
) {
    @Transactional(readOnly = true)
    fun list(): SunriseSpotListView {
        val today = LocalDate.now(clock)
        val newYear = newYearOf(today)
        val spots = findSpots(today).map { located ->
            located to SunriseCalculator.sunrise(newYear, located.latitude, located.longitude)
        }
        val gridHours = spots.associate { (located, newYearSunrise) ->
            located.festival.id to newYearSunrise?.let { at ->
                gridConverter.toGrid(located.latitude, located.longitude)
                    .let { ForecastGridHour(it.nx, it.ny, nearestHour(at)) }
            }
        }
        val skies = skyService.skyAt(newYear, gridHours.values.filterNotNull())

        val items = spots.map { (located, newYearSunrise) ->
            val festival = located.festival
            SunriseSpotView(
                id = requireNotNull(festival.id),
                name = festival.name,
                venue = festival.venue,
                latitude = located.latitude,
                longitude = located.longitude,
                startsOn = festival.startsOn,
                endsOn = festival.endsOn,
                newYearSunriseAt = newYearSunrise,
                todaySunriseAt = SunriseCalculator.sunrise(today, located.latitude, located.longitude),
                newYearSky = gridHours[festival.id]?.let(skies::get),
            )
        }.sortedWith(compareBy(nullsLast()) { it: SunriseSpotView -> it.newYearSunriseAt }.thenBy { it.id })
        return SunriseSpotListView(newYearDate = newYear, spots = items)
    }

    /** 단기예보를 모아 둘 일출 명소 격자. 같은 격자는 한 번만 준다. */
    @Transactional(readOnly = true)
    fun forecastGrids(): List<GridCoordinate> =
        findSpots(LocalDate.now(clock))
            .map { gridConverter.toGrid(it.latitude, it.longitude) }
            .distinct()

    private fun findSpots(today: LocalDate): List<LocatedFestival> =
        festivalRepository.findLocatedEndingOnOrAfter(FestivalKind.SUNRISE, today).mapNotNull { festival ->
            val latitude = festival.latitude ?: return@mapNotNull null
            val longitude = festival.longitude ?: return@mapNotNull null
            LocatedFestival(festival, latitude, longitude)
        }

    private fun nearestHour(at: Instant): Int {
        val local = at.atZone(KST)
        val hour = if (local.minute >= HALF_HOUR_MINUTES) local.hour + 1 else local.hour
        return hour.coerceAtMost(LAST_HOUR)
    }

    private data class LocatedFestival(
        val festival: Festival,
        val latitude: Double,
        val longitude: Double,
    )

    companion object {
        private val KST: ZoneId = ZoneId.of("Asia/Seoul")
        private const val HALF_HOUR_MINUTES = 30
        private const val LAST_HOUR = 23

        /** 1월 1일 당일에는 그날, 그 밖에는 다음 해 1월 1일. */
        internal fun newYearOf(today: LocalDate): LocalDate =
            if (today.monthValue == 1 && today.dayOfMonth == 1) today else LocalDate.of(today.year + 1, 1, 1)
    }
}
