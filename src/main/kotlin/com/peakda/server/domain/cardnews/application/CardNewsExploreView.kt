package com.peakda.server.domain.cardnews.application

data class CardNewsExploreView(
    val featured: CardNewsFeaturedView?,
    val seasonStories: List<CardNewsCardView>,
    val otherSeasonStories: List<CardNewsCardView>,
)
