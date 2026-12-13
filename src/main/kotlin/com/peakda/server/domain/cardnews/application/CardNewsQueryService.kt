package com.peakda.server.domain.cardnews.application

import com.peakda.server.domain.cardnews.entity.CardNewsSpot
import com.peakda.server.domain.cardnews.entity.CardNewsStatus
import com.peakda.server.domain.cardnews.entity.CardNewsType
import com.peakda.server.domain.cardnews.exception.CardNewsNotFoundException
import com.peakda.server.domain.cardnews.repository.CardNewsRepository
import com.peakda.server.domain.cardnews.repository.CardNewsSpotRepository
import com.peakda.server.domain.collection.entity.CollectionSeason
import com.peakda.server.domain.seasonal.entity.BloomStatus
import com.peakda.server.domain.spot.application.SpotPreviewService
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.repository.SpotRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

@Service
class CardNewsQueryService(
    private val cardNewsRepository: CardNewsRepository,
    private val cardNewsSpotRepository: CardNewsSpotRepository,
    private val spotRepository: SpotRepository,
    private val spotPreviewService: SpotPreviewService,
    private val assembler: CardNewsViewAssembler,
) {
    @Transactional(readOnly = true)
    fun explore(today: LocalDate): CardNewsExploreView {
        val featured = cardNewsRepository.findExposedOn(
            CardNewsStatus.PUBLISHED,
            CardNewsType.SPOT_RECOMMENDATION,
            representative = true,
            date = today,
            pageable = PageRequest.of(0, 1),
        ).firstOrNull()?.let { assembler.featured(it, FEATURED_SPOT_LIMIT) }
        val seasonStories = cardNewsRepository.findExposedOn(
            CardNewsStatus.PUBLISHED,
            CardNewsType.SEASON_STORY,
            representative = null,
            date = today,
            pageable = PageRequest.of(0, SEASON_STORY_LIMIT),
        )
        val otherSeasonStories = cardNewsRepository.findArchivedEndedBefore(
            CardNewsStatus.PUBLISHED,
            CardNewsType.SEASON_STORY,
            seasonOf(today),
            today,
            PageRequest.of(0, OTHER_SEASON_STORY_LIMIT),
        )
        return CardNewsExploreView(
            featured = featured,
            seasonStories = assembler.cardsWithSpots(seasonStories),
            otherSeasonStories = assembler.cardsWithSpots(otherSeasonStories),
        )
    }

    @Transactional(readOnly = true)
    fun archive(type: CardNewsType?, today: LocalDate, pageable: Pageable): Page<CardNewsCardView> {
        val page = cardNewsRepository.findExposedOrArchived(CardNewsStatus.PUBLISHED, type, today, pageable)
        return PageImpl(assembler.cardsWithSpots(page.content), page.pageable, page.totalElements)
    }

    @Transactional(readOnly = true)
    fun detail(id: Long, userId: Long?, today: LocalDate): CardNewsDetailView {
        val cardNews = cardNewsRepository.findById(id).orElse(null)
            ?.takeIf { it.status == CardNewsStatus.PUBLISHED && !it.exposureStartsOn.isAfter(today) }
            ?: throw CardNewsNotFoundException()
        return assembler.detail(cardNews, userId, forAdmin = false)
    }

    @Transactional(readOnly = true)
    fun peakSpots(userId: Long?, today: LocalDate): List<CardNewsSpotView> {
        val picked = mutableListOf<CardNewsSpot>()
        val seenSpotIds = mutableSetOf<Long>()
        val spotsById = mutableMapOf<Long, Spot>()
        val statuses = mutableMapOf<Long, BloomStatus>()
        var pageable: Pageable = PageRequest.of(0, PEAK_SPOT_SCAN_SIZE)
        while (picked.size < PEAK_SPOT_LIMIT) {
            val posts = cardNewsRepository.findStartedOn(CardNewsStatus.PUBLISHED, CardNewsType.SPOT_RECOMMENDATION, today, pageable)
            val linksByCardNewsId = posts.content.takeIf { it.isNotEmpty() }
                ?.let { cardNewsSpotRepository.findByCardNewsIdInOrderByCardNewsIdAscChipOrderAsc(it.map { post -> requireNotNull(post.id) }) }
                .orEmpty()
                .groupBy { it.cardNewsId }
            val candidates = posts.content.flatMap { linksByCardNewsId[it.id].orEmpty() }.filter { seenSpotIds.add(it.spotId) }
            if (candidates.isNotEmpty()) {
                val visibleSpots = spotRepository.findAllById(candidates.map { it.spotId }).filter { it.visible }.associateBy { requireNotNull(it.id) }
                val pageStatuses = spotPreviewService.representativeStatuses(visibleSpots.values)
                candidates.filter { pageStatuses[it.spotId] in PEAK_SPOT_STATUSES }
                    .take(PEAK_SPOT_LIMIT - picked.size)
                    .forEach { link ->
                        picked += link
                        spotsById[link.spotId] = visibleSpots.getValue(link.spotId)
                        statuses[link.spotId] = pageStatuses.getValue(link.spotId)
                    }
            }
            if (!posts.hasNext()) break
            pageable = posts.nextPageable()
        }
        return assembler.userSpots(picked, spotsById, statuses, userId)
    }

    @Transactional(readOnly = true)
    fun weeklyRecommendations(year: Int?, today: LocalDate): CardNewsWeeklyView {
        val selectedYear = year ?: CardNewsWeek.of(today).year
        val years = cardNewsRepository.findStartedWeekYears(
            CardNewsStatus.PUBLISHED.name,
            CardNewsType.SPOT_RECOMMENDATION.name,
            today,
        )
        val posts = cardNewsRepository.findStartedBetween(
            CardNewsStatus.PUBLISHED,
            CardNewsType.SPOT_RECOMMENDATION,
            CardNewsWeek.firstOf(selectedYear).startsOn,
            CardNewsWeek.firstOf(selectedYear + 1).startsOn.minusDays(1),
            today,
        )
        val weeks = assembler.cardsWithSpots(posts)
            .groupBy { CardNewsWeek.of(it.cardNews.exposureStartsOn) }
            .toSortedMap(compareByDescending { it.startsOn })
            .map { (week, cards) -> CardNewsWeekView(week, cards) }
        return CardNewsWeeklyView(years = years, year = selectedYear, totalCount = posts.size, weeks = weeks)
    }

    private fun seasonOf(date: LocalDate): CollectionSeason = when (date.monthValue) {
        in 3..5 -> CollectionSeason.SPRING
        in 6..8 -> CollectionSeason.SUMMER
        in 9..11 -> CollectionSeason.AUTUMN
        else -> CollectionSeason.WINTER
    }

    companion object {
        private const val FEATURED_SPOT_LIMIT = 4
        private const val SEASON_STORY_LIMIT = 20
        private const val OTHER_SEASON_STORY_LIMIT = 4
        private const val PEAK_SPOT_LIMIT = 8
        private const val PEAK_SPOT_SCAN_SIZE = 20
        private val PEAK_SPOT_STATUSES = setOf(BloomStatus.PEAK, BloomStatus.STARTED)
    }
}
