package com.peakda.server.domain.cardnews.application

import com.peakda.server.common.address.Province
import com.peakda.server.common.storage.ObjectKeyUrlResolver
import com.peakda.server.domain.cardnews.entity.CardNews
import com.peakda.server.domain.cardnews.entity.CardNewsSpot
import com.peakda.server.domain.cardnews.repository.CardNewsPartnerLinkRepository
import com.peakda.server.domain.cardnews.repository.CardNewsSlideRepository
import com.peakda.server.domain.cardnews.repository.CardNewsSpotRepository
import com.peakda.server.domain.seasonal.entity.BloomStatus
import com.peakda.server.domain.spot.application.SpotPreviewService
import com.peakda.server.domain.spot.application.SpotThumbnailResolver
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.repository.SpotFavoriteRepository
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import com.peakda.server.domain.spot.repository.SpotRepository
import org.springframework.stereotype.Component

@Component
class CardNewsViewAssembler(
    private val slideRepository: CardNewsSlideRepository,
    private val cardNewsSpotRepository: CardNewsSpotRepository,
    private val partnerLinkRepository: CardNewsPartnerLinkRepository,
    private val spotRepository: SpotRepository,
    private val spotFavoriteRepository: SpotFavoriteRepository,
    private val spotPreviewService: SpotPreviewService,
    private val spotThumbnailResolver: SpotThumbnailResolver,
    private val spotRecordRepository: SpotRecordRepository,
    private val objectKeyUrlResolver: ObjectKeyUrlResolver,
) {
    fun card(cardNews: CardNews): CardNewsCardView =
        CardNewsCardView(cardNews, objectKeyUrlResolver.resolve(cardNews.coverImageKey))

    fun cardsWithSpots(cardNewsList: List<CardNews>): List<CardNewsCardView> {
        if (cardNewsList.isEmpty()) return emptyList()
        val links = cardNewsSpotRepository.findByCardNewsIdInOrderByCardNewsIdAscChipOrderAsc(cardNewsList.map { requireNotNull(it.id) })
        val spotsById = if (links.isEmpty()) {
            emptyMap()
        } else {
            spotRepository.findAllById(links.map { it.spotId }.distinct()).filter { it.visible }.associateBy { requireNotNull(it.id) }
        }
        val chipsByCardNewsId = links.groupBy { it.cardNewsId }.mapValues { (_, cardNewsLinks) ->
            cardNewsLinks.mapNotNull { link -> spotsById[link.spotId]?.let { chip(link, it) } }
        }
        return cardNewsList.map { card(it).copy(spots = chipsByCardNewsId[it.id].orEmpty()) }
    }

    fun featured(cardNews: CardNews, maxSpots: Int): CardNewsFeaturedView? {
        val spots = spots(cardNews, userId = null, includeHidden = false, forUser = false)
        if (spots.isEmpty()) return null
        val chips = spots.take(maxSpots)
        return CardNewsFeaturedView(card(cardNews).copy(spots = spots), regionText(chips), chips)
    }

    fun detail(cardNews: CardNews, userId: Long?, forAdmin: Boolean): CardNewsDetailView {
        val cardNewsId = requireNotNull(cardNews.id)
        val spots = spots(cardNews, userId, includeHidden = true, forUser = !forAdmin)
        return CardNewsDetailView(
            card = card(cardNews),
            slides = slideRepository.findByCardNewsIdOrderBySortOrderAsc(cardNewsId)
                .map { CardNewsSlideView(it.sortOrder, it.imageKey, objectKeyUrlResolver.resolve(it.imageKey)) },
            regionText = regionText(spots),
            spots = spots,
            partnerLinks = partnerLinkRepository.findByCardNewsIdOrderBySortOrderAsc(cardNewsId)
                .filter { forAdmin || it.active },
        )
    }

    fun userSpots(
        links: List<CardNewsSpot>,
        spotsById: Map<Long, Spot>,
        statuses: Map<Long, BloomStatus>,
        userId: Long?,
    ): List<CardNewsSpotView> {
        if (spotsById.isEmpty()) return emptyList()
        val thumbnails = spotThumbnailResolver.resolve(spotsById.values)
        val latestRecordDates = spotRecordRepository
            .findLatestRecordDates(spotsById.keys, SpotRecordStatus.PUBLISHED.name)
            .associate { it.spotId to it.latestRecordDate }
        val favorites = userId?.let {
            spotFavoriteRepository.findByUserIdAndSpotIdIn(it, spotsById.keys.toList()).associateBy { favorite -> favorite.spotId }
        }.orEmpty()
        return links.mapNotNull { link ->
            val spot = spotsById[link.spotId] ?: return@mapNotNull null
            val favorite = favorites[link.spotId]
            chip(link, spot).copy(
                status = statuses[link.spotId],
                favorited = favorite != null,
                notifyEnabled = favorite?.notifyEnabled ?: false,
                thumbnailUrl = thumbnails[link.spotId],
                latestRecordDate = latestRecordDates[link.spotId],
            )
        }
    }

    private fun spots(
        cardNews: CardNews,
        userId: Long?,
        includeHidden: Boolean,
        forUser: Boolean,
    ): List<CardNewsSpotView> {
        val links = cardNewsSpotRepository.findByCardNewsIdOrderByChipOrderAsc(requireNotNull(cardNews.id))
        if (links.isEmpty()) return emptyList()
        val spotsById = spotRepository.findAllById(links.map { it.spotId }.distinct())
            .filter { includeHidden || it.visible }
            .associateBy { requireNotNull(it.id) }
        if (!forUser) return links.mapNotNull { link -> spotsById[link.spotId]?.let { chip(link, it) } }
        return userSpots(links, spotsById, spotPreviewService.representativeStatuses(spotsById.values), userId)
    }

    private fun chip(link: CardNewsSpot, spot: Spot) = CardNewsSpotView(
        link = link,
        spot = spot,
        region = Province.shortRegion(spot.address),
        status = null,
        favorited = false,
        notifyEnabled = false,
    )

    private fun regionText(spots: List<CardNewsSpotView>): String? =
        spots.mapNotNull { Province.ofAddress(it.spot.address)?.shortName }
            .distinct()
            .joinToString("·")
            .ifEmpty { null }
}
