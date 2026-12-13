package com.peakda.server.domain.cardnews.application

import com.peakda.server.domain.cardnews.entity.CardNewsSpot
import com.peakda.server.domain.seasonal.entity.BloomStatus
import com.peakda.server.domain.spot.entity.Spot
import java.time.LocalDate

data class CardNewsSpotView(
    val link: CardNewsSpot,
    val spot: Spot,
    val region: String?,
    val status: BloomStatus?,
    val favorited: Boolean,
    val notifyEnabled: Boolean,
    val thumbnailUrl: String? = null,
    val latestRecordDate: LocalDate? = null,
)
