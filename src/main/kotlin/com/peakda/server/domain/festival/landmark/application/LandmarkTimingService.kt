package com.peakda.server.domain.festival.landmark.application

import com.peakda.server.domain.festival.application.FestivalExposure
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.entity.FestivalLandmark
import com.peakda.server.domain.festival.landmark.entity.LandmarkDateRuleType
import com.peakda.server.domain.festival.landmark.exception.LandmarkNotFoundException
import com.peakda.server.domain.festival.landmark.exception.LandmarkTimingDateInvalidException
import com.peakda.server.domain.festival.landmark.repository.FestivalLandmarkRepository
import com.peakda.server.domain.festival.landmark.repository.LandmarkDateRuleRepository
import com.peakda.server.domain.festival.repository.FestivalEditorialRepository
import com.peakda.server.domain.festival.repository.FestivalRepository
import com.peakda.server.domain.sunrise.application.SunriseCalculator
import com.peakda.server.domain.weather.application.ForecastGridHour
import com.peakda.server.domain.weather.application.MidForecastRegionResolver
import com.peakda.server.domain.weather.application.MidForecastSkyService
import com.peakda.server.domain.weather.application.ShortForecastSkyService
import com.peakda.server.domain.weather.application.WeatherSky
import com.peakda.server.infrastructure.external.kma.GridConverter
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 고른 날짜의 트리·일출 명소 관람 타이밍. 해 시각은 해발 0m 기준 계산값이다. */
@Service
class LandmarkTimingService(
    private val festivalRepository: FestivalRepository,
    private val editorialRepository: FestivalEditorialRepository,
    private val landmarkRepository: FestivalLandmarkRepository,
    private val dateRuleRepository: LandmarkDateRuleRepository,
    private val shortForecastSkyService: ShortForecastSkyService,
    private val midForecastSkyService: MidForecastSkyService,
    private val gridConverter: GridConverter,
    private val clock: Clock = Clock.system(KST),
) {
    /** [date] 가 없으면 화면이 처음 고르는 날(일출은 내일, 오늘 해가 뜨기 전이면 오늘. 트리는 오늘)을 쓴다. */
    @Transactional(readOnly = true)
    fun timing(festivalId: Long, date: LocalDate?): LandmarkTimingView {
        val festival = findPublicLandmark(festivalId)
        val today = LocalDate.now(clock)
        val selected = date ?: festival.defaultDate(today)
        if (selected < today || selected > today.plusDays(MAX_DAYS_AHEAD)) throw LandmarkTimingDateInvalidException()

        val landmark = landmarkRepository.findByFestivalId(festivalId)
        // LandmarkDateRuleType 선언 순서가 겹칠 때의 우선순위다. 같은 유형이면 관리자가 먼저 적은 것을 쓴다.
        val rules = dateRuleRepository
            .findByFestivalIdAndStartsOnLessThanEqualAndEndsOnGreaterThanEqualOrderBySortOrderAsc(festivalId, selected, selected)
            .sortedBy { it.ruleType }
        return LandmarkTimingView(
            festivalId = festivalId,
            kind = festival.kind,
            date = selected,
            closed = selected.dayOfWeek in landmark?.closedWeekdays.orEmpty() ||
                rules.any { it.ruleType == LandmarkDateRuleType.CLOSED },
            dateRule = rules.firstOrNull()
                ?.let { LandmarkDetailView.DateRule(it.startsOn, it.endsOn, it.ruleType, it.content, it.alternative) },
            sunrise = if (festival.kind == FestivalKind.SUNRISE) sunrise(festival, landmark, selected, today) else null,
            lighting = if (festival.kind == FestivalKind.TREE) lighting(festival, landmark, selected) else null,
        )
    }

    private fun findPublicLandmark(festivalId: Long): Festival {
        val festival = festivalRepository.findByIdOrNull(festivalId)?.takeIf { it.kind in FestivalKind.LANDMARKS }
            ?: throw LandmarkNotFoundException()
        val published = editorialRepository.findByFestivalIdAndStatus(festivalId, FestivalEditorialStatus.PUBLISHED) != null
        if (!FestivalExposure.isPublic(festival.kind, published)) throw LandmarkNotFoundException()
        return festival
    }

    private fun Festival.defaultDate(today: LocalDate): LocalDate {
        if (kind != FestivalKind.SUNRISE) return today
        val todaySunrise = at(today, SunriseCalculator::sunrise)
        return if (todaySunrise != null && clock.instant() < todaySunrise) today else today.plusDays(1)
    }

    private fun sunrise(festival: Festival, landmark: FestivalLandmark?, date: LocalDate, today: LocalDate): LandmarkTimingView.Sunrise {
        val sunriseAt = festival.at(date, SunriseCalculator::sunrise)
        val forecastStartsOn = date.minusDays(FORECAST_DAYS)
        val dawnSky = if (forecastStartsOn <= today && sunriseAt != null) dawnSky(festival, landmark, date, sunriseAt) else null
        return LandmarkTimingView.Sunrise(
            sunriseAt = sunriseAt,
            civilDawnAt = festival.at(date, SunriseCalculator::civilDawn),
            dawnSky = dawnSky,
            // 예보가 열리는 날에도 아침 중기예보를 받기 전까지는 하늘이 비어 있다.
            dawnSkyAvailableFrom = forecastStartsOn.takeIf { dawnSky == null && it >= today },
        )
    }

    /** 단기예보에 그 시각이 있으면 단기예보를, 없으면 중기예보 오전 하늘을 쓴다. */
    private fun dawnSky(festival: Festival, landmark: FestivalLandmark?, date: LocalDate, sunriseAt: Instant): WeatherSky? {
        val grid = gridConverter.toGrid(festival.latitude ?: return null, festival.longitude ?: return null)
        val nearest = ForecastGridHour.nearest(grid.nx, grid.ny, sunriseAt)
        // 단기예보 마지막 날은 3시간 간격이라 가장 가까운 정시가 비어 있을 수 있다.
        val points = listOf(nearest, nearest.copy(hour = nearest.hour - 1), nearest.copy(hour = nearest.hour + 1))
        val skies = shortForecastSkyService.skyAt(date, points)
        return points.firstNotNullOfOrNull(skies::get)
            ?: (MidForecastRegionResolver.resolveByAddress(festival.roadAddress)
                ?: MidForecastRegionResolver.resolveByAddress(landmark?.regionLabel))
                ?.let { midForecastSkyService.morningSky(it, date) }
    }

    private fun lighting(festival: Festival, landmark: FestivalLandmark?, date: LocalDate): LandmarkTimingView.Lighting {
        val lightsOnAt = landmark?.lightsOnAt
        val lightsOffAt = landmark?.lightsOffAt
        // 소등이 점등보다 이르거나 같으면 자정을 넘긴 다음 날 소등이다.
        val offDate = if (lightsOnAt != null && lightsOffAt != null && lightsOffAt <= lightsOnAt) date.plusDays(1) else date
        return LandmarkTimingView.Lighting(
            sunsetAt = festival.at(date, SunriseCalculator::sunset),
            civilDuskAt = festival.at(date, SunriseCalculator::civilDusk),
            lightsOnAt = lightsOnAt?.let { date.atTime(it).atZone(KST).toInstant() },
            lightsOffAt = lightsOffAt?.let { offDate.atTime(it).atZone(KST).toInstant() },
        )
    }

    private fun Festival.at(date: LocalDate, calculate: (LocalDate, Double, Double) -> Instant?): Instant? {
        return calculate(date, latitude ?: return null, longitude ?: return null)
    }

    companion object {
        private val KST: ZoneId = ZoneId.of("Asia/Seoul")
        private const val MAX_DAYS_AHEAD = 365L

        /** 중기예보가 닿는 날수. */
        private const val FORECAST_DAYS = 10L
    }
}
