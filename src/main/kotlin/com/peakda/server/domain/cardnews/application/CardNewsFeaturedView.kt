package com.peakda.server.domain.cardnews.application

data class CardNewsFeaturedView(
    val card: CardNewsCardView,
    val regionText: String?,
    val spots: List<CardNewsSpotView>,
)
