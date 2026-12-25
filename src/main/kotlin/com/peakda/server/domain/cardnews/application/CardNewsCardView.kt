package com.peakda.server.domain.cardnews.application

import com.peakda.server.domain.cardnews.entity.CardNews

data class CardNewsCardView(
    val cardNews: CardNews,
    val coverImageUrl: String?,
    val spots: List<CardNewsSpotView> = emptyList(),
)
