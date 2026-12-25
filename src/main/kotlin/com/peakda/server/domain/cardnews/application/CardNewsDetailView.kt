package com.peakda.server.domain.cardnews.application

import com.peakda.server.domain.cardnews.entity.CardNewsPartnerLink

data class CardNewsDetailView(
    val card: CardNewsCardView,
    val slides: List<CardNewsSlideView>,
    val regionText: String?,
    val spots: List<CardNewsSpotView>,
    val partnerLinks: List<CardNewsPartnerLink>,
)
