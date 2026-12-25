package com.peakda.server.domain.cardnews.presentation.response

import com.peakda.server.domain.cardnews.application.CardNewsSpotView
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "이번 주 가볼 곳의 지금 절정인 명소")
data class CardNewsPeakSpotsResponse(
    @field:Schema(description = "절정, 피기 시작 명소. 최근 발행한 가볼 곳 글의 명소가 먼저, 같은 글 안에서는 칩 순서. 최대 8개")
    val spots: List<CardNewsSpotResponse>,
) {
    companion object {
        fun from(views: List<CardNewsSpotView>) = CardNewsPeakSpotsResponse(views.map(CardNewsSpotResponse::from))
    }
}
