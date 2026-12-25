package com.peakda.server.domain.explore.application

import com.peakda.server.common.storage.ObjectKeyUrlResolver
import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.domain.attraction.entity.Attraction
import com.peakda.server.domain.attraction.repository.AttractionRepository
import com.peakda.server.domain.curation.application.CurationQueryService
import com.peakda.server.domain.explore.presentation.response.ExploreFestivalListResponse
import com.peakda.server.domain.explore.presentation.response.ExploreResponse
import com.peakda.server.domain.explore.presentation.response.ExploreResponse.ExploreFestivalItem
import com.peakda.server.domain.explore.presentation.response.ExploreResponse.ExploreSpotItem
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.application.FestivalDetailProperties
import com.peakda.server.domain.festival.application.FestivalExposure
import com.peakda.server.domain.festival.application.FestivalPhaseResolver
import com.peakda.server.domain.festival.application.hasUndecidedEnd
import com.peakda.server.domain.festival.entity.FestivalEditorial
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.repository.FestivalEditorialRepository
import com.peakda.server.domain.festival.repository.FestivalRepository
import com.peakda.server.domain.seasonal.application.BloomBaseDateResolver
import com.peakda.server.domain.seasonal.entity.BloomCategory
import com.peakda.server.domain.seasonal.entity.BloomStatus
import com.peakda.server.domain.seasonal.entity.SeasonalBloomEstimate
import com.peakda.server.domain.seasonal.repository.SeasonalBloomEstimateRepository
import com.peakda.server.domain.spot.entity.SpotFavorite
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.repository.SpotFavoriteRepository
import com.peakda.server.domain.spot.repository.SpotRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.PageRequest as SpringPageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * 탐색 탭(SCR-022) 큐레이션.
 *
 * 개화 추정·명소·스팟·찜·축제·에디터 큐레이션은 도메인별로 조회한 뒤 id로 결합한다.
 * 스팟 섹션 판정과 대표 카테고리 선별, 꽃축제·지역 표시는 application 계층에서 수행한다.
 */
@Service
class ExploreService(
    private val seasonalBloomEstimateRepository: SeasonalBloomEstimateRepository,
    private val bloomBaseDateResolver: BloomBaseDateResolver,
    private val attractionRepository: AttractionRepository,
    private val spotRepository: SpotRepository,
    private val spotFavoriteRepository: SpotFavoriteRepository,
    private val festivalRepository: FestivalRepository,
    private val festivalEditorialRepository: FestivalEditorialRepository,
    private val objectKeyUrlResolver: ObjectKeyUrlResolver,
    private val festivalDetailProperties: FestivalDetailProperties,
    private val curationQueryService: CurationQueryService,
    private val properties: ExploreProperties,
) {

    @Transactional(readOnly = true)
    fun explore(userId: Long?, category: BloomCategory?, today: LocalDate): ExploreResponse {
        val baseDate = bloomBaseDateResolver.currentBaseDate()
        val peakNow = findSection(
            baseDate = baseDate,
            status = BloomStatus.PEAK,
            pageable = SpringPageRequest.of(0, properties.peakNowSize),
            category = category,
        )
        val nextWeek = findSection(
            baseDate = baseDate,
            status = BloomStatus.STARTED,
            pageable = SpringPageRequest.of(0, properties.nextWeekSize),
            category = category,
        )
        val spotAssembly = loadSpotAssembly(listOf(peakNow, nextWeek), userId)

        return ExploreResponse(
            baseDate = baseDate,
            today = today,
            peakNow = peakNow.toItems(spotAssembly),
            nextWeek = nextWeek.toItems(spotAssembly),
            festivals = festivalItems(category, today, includeUnconfirmed = false).take(properties.festivalSize),
            curations = curationQueryService.cards(SpringPageRequest.of(0, properties.curationSize)).content,
        )
    }

    @Transactional(readOnly = true)
    fun spots(
        userId: Long?,
        section: ExploreSection,
        category: BloomCategory?,
        pageRequest: PageRequest,
    ): PageResponse<ExploreSpotItem> {
        val sectionData = findSection(
            baseDate = bloomBaseDateResolver.currentBaseDate(),
            status = section.status,
            pageable = pageRequest.toPageable(),
            category = category,
        )
        val content = sectionData.toItems(loadSpotAssembly(listOf(sectionData), userId))
        return sectionData.page.toPageResponse(content)
    }

    @Transactional(readOnly = true)
    fun festivals(category: BloomCategory?, today: LocalDate): ExploreFestivalListResponse =
        ExploreFestivalListResponse(festivalItems(category, today, includeUnconfirmed = true))

    private fun findSection(
        baseDate: LocalDate?,
        status: BloomStatus,
        pageable: Pageable,
        category: BloomCategory?,
    ): ExploreSpotSectionData {
        if (baseDate == null) return ExploreSpotSectionData(Page.empty(pageable), emptyMap())
        val page = if (category == null) {
            seasonalBloomEstimateRepository.findAttractionIdsByBaseDateAndStatus(baseDate, status, pageable)
        } else {
            seasonalBloomEstimateRepository.findAttractionIdsByBaseDateAndStatusAndBloomCategory(
                baseDate,
                status,
                category,
                pageable,
            )
        }
        if (page.isEmpty) return ExploreSpotSectionData(page, emptyMap())

        val estimates = if (category == null) {
            seasonalBloomEstimateRepository.findByBaseDateAndAttractionIdIn(baseDate, page.content)
        } else {
            seasonalBloomEstimateRepository.findByBaseDateAndAttractionIdInAndBloomCategory(
                baseDate,
                page.content,
                category,
            )
        }
        val representativeByAttraction = estimates
            .filter { it.status == status }
            .groupBy { it.attractionId }
            .mapValues { (_, rows) ->
                rows.sortedWith(
                    compareByDescending<SeasonalBloomEstimate> { it.confidence }
                        .thenBy { it.bloomCategory.name },
                ).first()
            }
        return ExploreSpotSectionData(page, representativeByAttraction)
    }

    private fun loadSpotAssembly(sections: List<ExploreSpotSectionData>, userId: Long?): ExploreSpotAssembly {
        val attractionIds = sections.flatMap { it.page.content }.distinct()
        if (attractionIds.isEmpty()) return ExploreSpotAssembly(emptyMap(), emptyMap(), emptyMap())
        val attractionsById = attractionRepository.findAllById(attractionIds)
            .filter { it.visible }
            .associateBy { requireNotNull(it.id) }
        val spotIdByAttraction = spotRepository.findByTypeAndAttractionIdIn(SpotType.ATTRACTION, attractionIds)
            .asSequence()
            .filter { it.visible }
            .mapNotNull { spot ->
                val attractionId = spot.attractionId ?: return@mapNotNull null
                val spotId = spot.id ?: return@mapNotNull null
                attractionId to spotId
            }
            .sortedBy { it.second }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, spotIds) -> spotIds.first() }
        val favoritesBySpot = if (userId == null || spotIdByAttraction.isEmpty()) {
            emptyMap()
        } else {
            spotFavoriteRepository.findByUserIdAndSpotIdIn(userId, spotIdByAttraction.values.toList())
                .associateBy { it.spotId }
        }
        return ExploreSpotAssembly(attractionsById, spotIdByAttraction, favoritesBySpot)
    }

    private fun ExploreSpotSectionData.toItems(assembly: ExploreSpotAssembly): List<ExploreSpotItem> =
        page.content.mapNotNull { attractionId ->
            val attraction = assembly.attractionsById[attractionId] ?: return@mapNotNull null
            val estimate = representativeByAttraction[attractionId] ?: return@mapNotNull null
            val spotId = assembly.spotIdByAttraction[attractionId]
            estimate.toResponse(attraction, spotId, spotId?.let(assembly.favoritesBySpot::get))
        }

    private fun SeasonalBloomEstimate.toResponse(
        attraction: Attraction,
        spotId: Long?,
        favorite: SpotFavorite?,
    ): ExploreSpotItem = ExploreSpotItem(
        spotId = spotId,
        attractionId = attractionId,
        name = attraction.title,
        address = attraction.addressMain,
        thumbnailUrl = attraction.cardImageUrl(),
        category = bloomCategory,
        displayName = bloomCategory.displayName,
        status = status,
        confidence = confidence,
        peakStartDate = peakStartDate,
        peakEndDate = peakEndDate,
        favorited = favorite != null,
        notifyEnabled = favorite?.notifyEnabled ?: false,
        latitude = attraction.latitude,
        longitude = attraction.longitude,
    )

    private fun festivalItems(category: BloomCategory?, today: LocalDate, includeUnconfirmed: Boolean): List<ExploreFestivalItem> {
        val until = today.plusDays(properties.festivalLookaheadDays)
        val candidates = festivalRepository.findExploreCandidates(
            today,
            until,
            category,
            FestivalExposure.PUBLIC,
            SpringPageRequest.of(0, properties.festivalCandidateSize),
        )
        val pinnedEditorials = festivalEditorialRepository.findByStatusAndPinnedAtIsNotNull(
            FestivalEditorialStatus.PUBLISHED,
        )
        val candidateIds = candidates.mapNotNull(Festival::id).toSet()
        val extraPinnedIds = pinnedEditorials.map { it.festivalId }.filterNot(candidateIds::contains)
        val pinnedFestivals = if (extraPinnedIds.isEmpty()) emptyList() else festivalRepository.findAllById(extraPinnedIds)
        val festivals = (candidates + pinnedFestivals).distinctBy(Festival::id)
            .filter { festival ->
                val startsOn = festival.startsOn ?: return@filter false
                festival.theme != null && startsOn <= until &&
                    (festival.hasUndecidedEnd || (festival.endsOn ?: startsOn) >= today)
            }
            .filter { includeUnconfirmed || it.isDateConfirmed || it.hasUndecidedEnd }
            .filter { category == null || it.bloomCategory == category }
        val festivalIds = festivals.mapNotNull(Festival::id)
        val editorialsByFestivalId = if (festivalIds.isEmpty()) {
            emptyMap()
        } else {
            festivalEditorialRepository.findByFestivalIdInAndStatus(
                festivalIds,
                FestivalEditorialStatus.PUBLISHED,
            ).associateBy { it.festivalId }
        }
        val (confirmed, unconfirmed) = festivals.partition { it.isDateConfirmed }
        val confirmedOrder = compareByDescending<Festival> { editorialsByFestivalId[it.id]?.pinnedAt }
            .thenBy { requireNotNull(it.startsOn) > today }
            .thenBy { requireNotNull(it.startsOn) <= today && it.hasUndecidedEnd }
            .thenBy { if (requireNotNull(it.startsOn) > today) it.startsOn else it.endsOn ?: it.startsOn }
            .thenBy { it.id }
        val unconfirmedOrder = compareBy<Festival> { it.startsOn }.thenBy { it.id }
        return (confirmed.sortedWith(confirmedOrder) + unconfirmed.sortedWith(unconfirmedOrder))
            .map { it.toFestivalItem(editorialsByFestivalId[it.id], today) }
    }

    @Transactional(readOnly = true)
    fun pastFestivals(
        year: Int?,
        month: Int?,
        pageRequest: PageRequest,
        today: LocalDate,
    ): ExplorePastFestivals<ExploreFestivalItem> {
        val from = today.minusYears(1)
        val to = today.minusDays(1)
        val years = festivalRepository.findExploreEndedYears(from, to, FestivalExposure.PUBLIC)
        val selectedYear = year ?: month?.let { latestYearOf(it, to) } ?: years.firstOrNull()
            ?: return ExplorePastFestivals(years, emptyList(), null, null, Page.empty(pageRequest.toPageable()))
        val yearFrom = maxOf(from, LocalDate.of(selectedYear, 1, 1))
        val yearTo = minOf(to, LocalDate.of(selectedYear, 12, 31))
        val months = if (yearFrom > yearTo) {
            emptyList()
        } else {
            festivalRepository.findExploreEndedMonths(yearFrom, yearTo, FestivalExposure.PUBLIC)
        }
        val selectedMonth = month ?: months.firstOrNull()
            ?: return ExplorePastFestivals(years, months, selectedYear, null, Page.empty(pageRequest.toPageable()))
        val yearMonth = YearMonth.of(selectedYear, selectedMonth)
        val monthFrom = maxOf(from, yearMonth.atDay(1))
        val monthTo = minOf(to, yearMonth.atEndOfMonth())
        if (monthFrom > monthTo) {
            return ExplorePastFestivals(years, months, selectedYear, selectedMonth, Page.empty(pageRequest.toPageable()))
        }
        val festivals = festivalRepository.findExploreEnded(monthFrom, monthTo, FestivalExposure.PUBLIC, pageRequest.toPageable())
        val festivalIds = festivals.content.mapNotNull(Festival::id)
        val editorialsByFestivalId = if (festivalIds.isEmpty()) {
            emptyMap()
        } else {
            festivalEditorialRepository.findByFestivalIdInAndStatus(festivalIds, FestivalEditorialStatus.PUBLISHED)
                .associateBy { it.festivalId }
        }
        return ExplorePastFestivals(
            years = years,
            months = months,
            year = selectedYear,
            month = selectedMonth,
            items = festivals.map { it.toFestivalItem(editorialsByFestivalId[it.id], today) },
        )
    }

    private fun latestYearOf(month: Int, until: LocalDate): Int =
        if (month <= until.monthValue) until.year else until.year - 1

    private fun Festival.toFestivalItem(editorial: FestivalEditorial?, today: LocalDate): ExploreFestivalItem {
        val startsOn = requireNotNull(startsOn)
        val theme = requireNotNull(theme)
        return ExploreFestivalItem(
            festivalId = requireNotNull(id),
            name = name,
            venue = venue,
            region = region(),
            startsOn = startsOn,
            endsOn = endsOn,
            endsInDays = endsOn?.let { ChronoUnit.DAYS.between(today, it) },
            theme = theme,
            category = bloomCategory,
            displayName = bloomCategory?.displayName ?: requireNotNull(theme.label),
            isDateConfirmed = isDateConfirmed,
            festivalSeriesId = seriesId,
            latitude = latitude,
            longitude = longitude,
            homepageUrl = homepageUrl,
            thumbnailUrl = editorial?.heroImageUrl?.let(objectKeyUrlResolver::resolve),
            phase = requireNotNull(
                FestivalPhaseResolver.resolve(
                    startsOn = startsOn,
                    endsOn = endsOn,
                    today = today,
                    endingSoonDays = festivalDetailProperties.endingSoonDays,
                    undecidedEnd = hasUndecidedEnd,
                ),
            ),
        )
    }

    /** Figma 카드의 지역 표시는 도로명 주소를 우선해 공백 기준 앞 두 토큰만 사용한다. */
    private fun Festival.region(): String? {
        val address = roadAddress ?: landLotAddress ?: return null
        return address.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString(" ")
            .ifBlank { null }
    }

    private fun Page<Long>.toPageResponse(content: List<ExploreSpotItem>): PageResponse<ExploreSpotItem> =
        PageResponse(
            content = content,
            page = number,
            size = size,
            totalElements = totalElements,
            totalPages = totalPages,
            hasNext = hasNext(),
        )

}
