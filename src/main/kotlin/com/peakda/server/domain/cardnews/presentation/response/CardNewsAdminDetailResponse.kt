package com.peakda.server.domain.cardnews.presentation.response

import com.peakda.server.domain.cardnews.application.CardNewsDetailView
import com.peakda.server.domain.cardnews.entity.CardNewsStatus
import com.peakda.server.domain.cardnews.entity.CardNewsType
import com.peakda.server.domain.collection.entity.CollectionSeason
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.time.LocalDate

@Schema(description = "관리자 카드뉴스 상세. 저장 요청과 같은 모양에 미리보기 URL을 더한다")
data class CardNewsAdminDetailResponse(
    @field:Schema(description = "카드뉴스 id", example = "12")
    val id: Long,

    @field:Schema(description = "유형", example = "SPOT_RECOMMENDATION")
    val type: CardNewsType,

    @field:Schema(description = "상태", example = "PUBLISHED")
    val status: CardNewsStatus,

    @field:Schema(description = "제목")
    val title: String,

    @field:Schema(description = "캡션 원문")
    val caption: String,

    @field:Schema(description = "표지 objectKey")
    val coverImageKey: String,

    @field:Schema(description = "표지 미리보기 URL")
    val coverImagePreviewUrl: String?,

    @field:Schema(description = "인스타 원문 링크")
    val sourceUrl: String?,

    @field:Schema(description = "시즌", example = "WINTER")
    val season: CollectionSeason,

    @field:Schema(description = "노출 시작일", example = "2026-12-14")
    val exposureStartsOn: LocalDate,

    @field:Schema(description = "노출 종료일", example = "2026-12-20")
    val exposureEndsOn: LocalDate,

    @field:Schema(description = "대표 여부", example = "true")
    val representative: Boolean,

    @field:Schema(description = "모음에 남기기", example = "false")
    val keepInArchive: Boolean,

    @field:Schema(description = "발행 시각. 임시저장이면 null")
    val publishedAt: Instant?,

    @field:Schema(description = "슬라이드. 순서대로")
    val slides: List<Slide>,

    @field:Schema(description = "연결 명소. 칩 순서대로, 숨긴 명소도 포함")
    val spots: List<Spot>,

    @field:Schema(description = "제휴 링크. 비활성 포함, 버튼 순서대로")
    val partnerLinks: List<PartnerLink>,
) {
    @Schema(name = "CardNewsAdminSlideResponse", description = "슬라이드")
    data class Slide(
        @field:Schema(description = "objectKey")
        val imageKey: String,

        @field:Schema(description = "미리보기 URL")
        val imagePreviewUrl: String?,
    )

    @Schema(name = "CardNewsAdminSpotResponse", description = "연결 명소")
    data class Spot(
        @field:Schema(description = "명소 id", example = "100")
        val spotId: Long,

        @field:Schema(description = "명소 이름", example = "속초 엑스포 타워")
        val name: String,

        @field:Schema(description = "짧은 지역 표기", example = "강원 속초시")
        val region: String?,

        @field:Schema(description = "노출 여부. false 면 사용자 화면에서 빠진다", example = "true")
        val visible: Boolean,

        @field:Schema(description = "출처 문구")
        val sourceNote: String?,

        @field:Schema(description = "출처 확인일", example = "2026-12-08")
        val checkedOn: LocalDate?,
    )

    @Schema(name = "CardNewsAdminPartnerLinkResponse", description = "제휴 링크")
    data class PartnerLink(
        @field:Schema(description = "링크 id", example = "7")
        val linkId: Long,

        @field:Schema(description = "제휴처 이름", example = "야놀자")
        val name: String,

        @field:Schema(description = "버튼 문구", example = "근처 숙소 보기")
        val buttonText: String,

        @field:Schema(description = "제휴 URL")
        val url: String,

        @field:Schema(description = "활성 여부", example = "true")
        val active: Boolean,
    )

    companion object {
        fun from(view: CardNewsDetailView): CardNewsAdminDetailResponse {
            val cardNews = view.card.cardNews
            return CardNewsAdminDetailResponse(
                id = requireNotNull(cardNews.id),
                type = cardNews.type,
                status = cardNews.status,
                title = cardNews.title,
                caption = cardNews.caption,
                coverImageKey = cardNews.coverImageKey,
                coverImagePreviewUrl = view.card.coverImageUrl,
                sourceUrl = cardNews.sourceUrl,
                season = cardNews.season,
                exposureStartsOn = cardNews.exposureStartsOn,
                exposureEndsOn = cardNews.exposureEndsOn,
                representative = cardNews.representative,
                keepInArchive = cardNews.keepInArchive,
                publishedAt = cardNews.publishedAt,
                slides = view.slides.map { Slide(it.imageKey, it.imageUrl) },
                spots = view.spots.map {
                    Spot(it.link.spotId, it.spot.name, it.region, it.spot.visible, it.link.sourceNote, it.link.checkedOn)
                },
                partnerLinks = view.partnerLinks.map {
                    PartnerLink(requireNotNull(it.id), it.name, it.buttonText, it.url, it.active)
                },
            )
        }
    }
}
