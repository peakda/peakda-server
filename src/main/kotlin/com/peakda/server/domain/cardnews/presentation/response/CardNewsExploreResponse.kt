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
        val spots: List<Chip>,
    ) {
        @Schema(name = "CardNewsChipResponse", description = "장소 칩. 찜, 개화 상태는 상세에서 준다")
        data class Chip(
            @field:Schema(description = "칩 순서(1부터)", example = "1")
            val chipOrder: Int,

            @field:Schema(description = "명소 id", example = "100")
            val spotId: Long,

            @field:Schema(description = "명소 이름", example = "속초 엑스포 타워")
            val name: String,

            @field:Schema(description = "시·도 약칭과 시군구. 알 수 없으면 null", example = "강원 속초시")
            val region: String?,
        )

        companion object {
            fun from(view: CardNewsFeaturedView) = Featured(
                card = CardNewsCardResponse.from(view.card),
                regionText = view.regionText,
                spots = view.spots.map { Chip(it.link.chipOrder, it.link.spotId, it.spot.name, it.region) },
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
