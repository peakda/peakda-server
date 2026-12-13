package com.peakda.server.domain.cardnews.presentation.response

import com.peakda.server.domain.cardnews.application.CardNewsCardView
import com.peakda.server.domain.cardnews.entity.CardNewsType
import com.peakda.server.domain.collection.entity.CollectionSeason
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.time.LocalDate

@Schema(description = "카드뉴스 카드")
data class CardNewsCardResponse(
    @field:Schema(description = "카드뉴스 id", example = "12")
    val id: Long,

    @field:Schema(description = "유형", example = "SEASON_STORY")
    val type: CardNewsType,

    @field:Schema(description = "제목. 줄바꿈 포함", example = "첫눈이 오면\n가고 싶은 곳")
    val title: String,

    @field:Schema(description = "표지 이미지 URL(4:5)")
    val coverImageUrl: String?,

    @field:Schema(description = "시즌", example = "WINTER")
    val season: CollectionSeason,

    @field:Schema(description = "발행 시각")
    val publishedAt: Instant?,

    @field:Schema(description = "노출 시작일(KST)", example = "2026-12-01")
    val exposureStartsOn: LocalDate,

    @field:Schema(description = "연결 명소 칩. 칩 순서대로, 숨긴 명소는 뺀다. 카드의 장소 줄은 첫 칩으로 그린다")
    val spots: List<CardNewsChipResponse>,
) {
    companion object {
        fun from(view: CardNewsCardView) = CardNewsCardResponse(
            id = requireNotNull(view.cardNews.id),
            type = view.cardNews.type,
            title = view.cardNews.title,
            coverImageUrl = view.coverImageUrl,
            season = view.cardNews.season,
            publishedAt = view.cardNews.publishedAt,
            exposureStartsOn = view.cardNews.exposureStartsOn,
            spots = view.spots.map(CardNewsChipResponse::from),
        )
    }
}
