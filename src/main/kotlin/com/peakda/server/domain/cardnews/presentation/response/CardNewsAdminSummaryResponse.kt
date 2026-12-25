package com.peakda.server.domain.cardnews.presentation.response

import com.peakda.server.domain.cardnews.application.CardNewsCardView
import com.peakda.server.domain.cardnews.entity.CardNewsStatus
import com.peakda.server.domain.cardnews.entity.CardNewsType
import com.peakda.server.domain.collection.entity.CollectionSeason
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.time.LocalDate

@Schema(description = "관리자 카드뉴스 목록 항목")
data class CardNewsAdminSummaryResponse(
    @field:Schema(description = "카드뉴스 id", example = "12")
    val id: Long,

    @field:Schema(description = "유형", example = "SEASON_STORY")
    val type: CardNewsType,

    @field:Schema(description = "상태", example = "DRAFT")
    val status: CardNewsStatus,

    @field:Schema(description = "제목")
    val title: String,

    @field:Schema(description = "시즌", example = "WINTER")
    val season: CollectionSeason,

    @field:Schema(description = "노출 시작일", example = "2026-12-14")
    val exposureStartsOn: LocalDate,

    @field:Schema(description = "노출 종료일", example = "2026-12-20")
    val exposureEndsOn: LocalDate,

    @field:Schema(description = "대표 여부", example = "false")
    val representative: Boolean,

    @field:Schema(description = "모음에 남기기", example = "false")
    val keepInArchive: Boolean,

    @field:Schema(description = "발행 시각. 임시저장이면 null")
    val publishedAt: Instant?,

    @field:Schema(description = "표지 미리보기 URL")
    val coverImagePreviewUrl: String?,
) {
    companion object {
        fun from(view: CardNewsCardView): CardNewsAdminSummaryResponse {
            val cardNews = view.cardNews
            return CardNewsAdminSummaryResponse(
                id = requireNotNull(cardNews.id),
                type = cardNews.type,
                status = cardNews.status,
                title = cardNews.title,
                season = cardNews.season,
                exposureStartsOn = cardNews.exposureStartsOn,
                exposureEndsOn = cardNews.exposureEndsOn,
                representative = cardNews.representative,
                keepInArchive = cardNews.keepInArchive,
                publishedAt = cardNews.publishedAt,
                coverImagePreviewUrl = view.coverImageUrl,
            )
        }
    }
}
