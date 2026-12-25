package com.peakda.server.domain.cardnews.application

data class CardNewsWeekView(
    val week: CardNewsWeek,
    val cards: List<CardNewsCardView>,
)
