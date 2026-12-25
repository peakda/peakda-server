package com.peakda.server.domain.cardnews.presentation.response

import com.peakda.server.domain.cardnews.application.CardNewsExploreView
import com.peakda.server.domain.cardnews.application.CardNewsFeaturedView
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "탐색 메인의 카드뉴스 묶음")
data class CardNewsExploreResponse(
    @field:Schema(description = "이번 주 가볼 곳. 노출 기간 안의 대표 명소 추천 중 최근 발행 1개. 보여 줄 명소가 없으면 null")
    val featured: Featured?,

    @field:Schema(description = "이번 주 계절 이야기. 노출 기간 안의 계절 이야기, 최근 발행 순")
    val seasonStories: List<CardNewsCardResponse>,

    @field:Schema(description = "알고 가면 다른 계절. 오늘 시즌과 같은 시즌의 지난 계절 이야기(모음에 남긴 글) 최근 4개")
    val otherSeasonStories: List<CardNewsCardResponse>,
) {
    @Schema(name = "CardNewsFeaturedResponse", description = "이번 주 가볼 곳")
    data class Featured(
        @field:Schema(description = "카드뉴스 카드")
        val card: CardNewsCardResponse,

        @field:Schema(description = "가볼 곳 시·도 약칭을 칩 순서대로 이은 문구", example = "강원·충북·경북")
        val regionText: String?,

        @field:Schema(description = "장소 칩. 칩 순서대로 최대 4개, 숨긴 명소는 뺀다")
        val spots: List<CardNewsChipResponse>,
    ) {

        companion object {
            fun from(view: CardNewsFeaturedView) = Featured(
                card = CardNewsCardResponse.from(view.card),
                regionText = view.regionText,
                spots = view.spots.map(CardNewsChipResponse::from),
            )
        }
    }

    companion object {
        fun from(view: CardNewsExploreView) = CardNewsExploreResponse(
            featured = view.featured?.let(Featured::from),
            seasonStories = view.seasonStories.map(CardNewsCardResponse::from),
            otherSeasonStories = view.otherSeasonStories.map(CardNewsCardResponse::from),
        )
    }
}
