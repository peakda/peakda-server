package com.peakda.server.domain.cardnews.presentation.response

import com.peakda.server.domain.cardnews.application.CardNewsWeekView
import com.peakda.server.domain.cardnews.application.CardNewsWeeklyView
import io.swagger.v3.oas.annotations.media.Schema
import java.time.LocalDate

@Schema(description = "이번 주 가볼 곳 주차별 목록")
data class CardNewsWeeklyResponse(
    @field:Schema(description = "가볼 곳 글이 있는 연도. 최근 순", example = "[2026, 2025]")
    val years: List<Int>,

    @field:Schema(description = "이번 응답의 연도", example = "2026")
    val year: Int,

    @field:Schema(description = "선택한 연도의 가볼 곳 글 개수", example = "3")
    val totalCount: Int,

    @field:Schema(description = "글이 있는 주. 최근 주 먼저")
    val weeks: List<Week>,
) {
    @Schema(name = "CardNewsWeekResponse", description = "주차. 월요일부터 일요일까지이고 그 주 목요일이 속한 달로 n월 n주를 정한다")
    data class Week(
        @field:Schema(description = "주차의 연도. 목요일 기준", example = "2026")
        val year: Int,

        @field:Schema(description = "주차의 달. 목요일 기준", example = "12")
        val month: Int,

        @field:Schema(description = "그 달의 몇째 주", example = "1")
        val weekOfMonth: Int,

        @field:Schema(description = "주 시작일(월요일)", example = "2026-11-30")
        val startsOn: LocalDate,

        @field:Schema(description = "주 종료일(일요일)", example = "2026-12-06")
        val endsOn: LocalDate,

        @field:Schema(description = "노출 시작일이 이 주에 속한 글. 최근 발행 순, 노출이 끝난 글도 포함")
        val items: List<CardNewsCardResponse>,
    ) {
        companion object {
            fun from(view: CardNewsWeekView) = Week(
                year = view.week.year,
                month = view.week.month,
                weekOfMonth = view.week.weekOfMonth,
                startsOn = view.week.startsOn,
                endsOn = view.week.endsOn,
                items = view.cards.map(CardNewsCardResponse::from),
            )
        }
    }

    companion object {
        fun from(view: CardNewsWeeklyView) = CardNewsWeeklyResponse(
            years = view.years,
            year = view.year,
            totalCount = view.totalCount,
            weeks = view.weeks.map(Week::from),
        )
    }
}
