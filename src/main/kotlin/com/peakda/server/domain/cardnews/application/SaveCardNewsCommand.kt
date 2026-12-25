package com.peakda.server.domain.cardnews.application

import com.peakda.server.domain.cardnews.entity.CardNews
import com.peakda.server.domain.cardnews.entity.CardNewsStatus
import com.peakda.server.domain.cardnews.entity.CardNewsType
import com.peakda.server.domain.collection.entity.CollectionSeason
import java.time.LocalDate

data class SaveCardNewsCommand(
    val type: CardNewsType,
    val status: CardNewsStatus,
    val title: String,
    val caption: String,
    val coverImageKey: String,
    val sourceUrl: String?,
    val season: CollectionSeason,
    val exposureStartsOn: LocalDate,
    val exposureEndsOn: LocalDate,
    val representative: Boolean,
    val keepInArchive: Boolean,
    val slideImageKeys: List<String>,
    val spots: List<SaveCardNewsSpotCommand>,
    val partnerLinks: List<SaveCardNewsPartnerLinkCommand>,
) {
    fun toEntity(): CardNews = CardNews(
        type = type,
        status = status,
        title = title,
        caption = caption,
        coverImageKey = coverImageKey,
        sourceUrl = sourceUrl,
        season = season,
        exposureStartsOn = exposureStartsOn,
        exposureEndsOn = exposureEndsOn,
        representative = representative,
        keepInArchive = keepInArchive,
    )
}
