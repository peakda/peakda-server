package com.peakda.server.domain.cardnews.application

data class CardNewsWeeklyView(
    val years: List<Int>,
    val year: Int,
    val totalCount: Int,
    val weeks: List<CardNewsWeekView>,
)
