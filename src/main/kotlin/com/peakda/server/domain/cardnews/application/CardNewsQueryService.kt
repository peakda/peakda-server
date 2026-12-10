package com.peakda.server.domain.cardnews.application

import com.peakda.server.domain.cardnews.entity.CardNewsStatus
import com.peakda.server.domain.cardnews.entity.CardNewsType
import com.peakda.server.domain.cardnews.exception.CardNewsNotFoundException
import com.peakda.server.domain.cardnews.repository.CardNewsRepository
import com.peakda.server.domain.collection.entity.CollectionSeason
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
    }
}
