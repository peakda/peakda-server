package com.peakda.server.domain.cardnews.presentation.response

import com.peakda.server.domain.cardnews.application.CardNewsDetailView
import com.peakda.server.domain.cardnews.entity.CardNewsType
import com.peakda.server.domain.collection.entity.CollectionSeason
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.time.LocalDate

@Schema(description = "카드뉴스 상세")
data class CardNewsDetailResponse(
    @field:Schema(description = "카드뉴스 id", example = "12")
    val id: Long,

    @field:Schema(description = "유형", example = "SPOT_RECOMMENDATION")
    val type: CardNewsType,

    @field:Schema(description = "제목. 줄바꿈 포함")
    val title: String,

    @field:Schema(description = "캡션 원문. 줄바꿈 포함")
    val caption: String,

    @field:Schema(description = "표지 이미지 URL(4:5)")
    val coverImageUrl: String?,

    @field:Schema(description = "슬라이드. 순서대로")
    val slides: List<Slide>,

    @field:Schema(description = "인스타 원문 링크. 없으면 null")
    val sourceUrl: String?,

    @field:Schema(description = "시즌", example = "WINTER")
    val season: CollectionSeason,

    @field:Schema(description = "노출 시작일", example = "2026-12-14")
    val exposureStartsOn: LocalDate,

    @field:Schema(description = "노출 종료일", example = "2026-12-20")
    val exposureEndsOn: LocalDate,

    @field:Schema(description = "발행 시각")
    val publishedAt: Instant?,

    @field:Schema(description = "연결 명소의 시·도 약칭을 칩 순서대로 이은 문구", example = "강원·충북")
    val regionText: String?,

    @field:Schema(description = "연결 명소. 칩 순서대로 모두 준다. 숨긴 명소는 visible 이 false 다")
    val spots: List<CardNewsSpotResponse>,

    @field:Schema(description = "활성 제휴 링크. 버튼 순서대로")
    val partnerLinks: List<PartnerLink>,
) {
    @Schema(name = "CardNewsSlideResponse", description = "슬라이드")
    data class Slide(
        @field:Schema(description = "순서(1부터)", example = "1")
        val order: Int,

        @field:Schema(description = "이미지 URL(4:5)")
        val imageUrl: String?,
    )

    @Schema(name = "CardNewsPartnerLinkResponse", description = "제휴 링크. 버튼을 누르면 goPath 로 이동시킨다(클릭을 기록하고 제휴 URL로 302)")
    data class PartnerLink(
        @field:Schema(description = "링크 id", example = "7")
        val linkId: Long,

        @field:Schema(description = "버튼 순서(1부터)", example = "1")
        val order: Int,

        @field:Schema(description = "제휴처 이름", example = "야놀자")
        val name: String,

        @field:Schema(description = "버튼 문구", example = "근처 숙소 보기")
        val buttonText: String,

        @field:Schema(description = "API 서버 기준 이동 경로. 클릭을 기록하고 제휴 URL로 302 이동한다", example = "/api/card-news/partner-links/7/go")
        val goPath: String,
    )

    companion object {
        fun from(view: CardNewsDetailView): CardNewsDetailResponse {
            val cardNews = view.card.cardNews
            return CardNewsDetailResponse(
                id = requireNotNull(cardNews.id),
                type = cardNews.type,
                title = cardNews.title,
                caption = cardNews.caption,
                coverImageUrl = view.card.coverImageUrl,
                slides = view.slides.map { Slide(it.order, it.imageUrl) },
                sourceUrl = cardNews.sourceUrl,
                season = cardNews.season,
                exposureStartsOn = cardNews.exposureStartsOn,
                exposureEndsOn = cardNews.exposureEndsOn,
                publishedAt = cardNews.publishedAt,
                regionText = view.regionText,
                spots = view.spots.map(CardNewsSpotResponse::from),
                partnerLinks = view.partnerLinks.map {
                    val linkId = requireNotNull(it.id)
                    PartnerLink(linkId, it.sortOrder, it.name, it.buttonText, "/api/card-news/partner-links/$linkId/go")
                },
            )
        }
    }
}
