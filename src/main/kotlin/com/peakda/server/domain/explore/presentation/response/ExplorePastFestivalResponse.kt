package com.peakda.server.domain.explore.presentation.response

import com.peakda.server.common.page.PageResponse
import com.peakda.server.common.page.toPageResponse
import com.peakda.server.domain.explore.application.ExplorePastFestivals
import com.peakda.server.domain.explore.presentation.response.ExploreResponse.ExploreFestivalItem
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "최근 1년 안에 끝난 탐색 축제의 연도, 달, 선택한 달의 목록")
data class ExplorePastFestivalResponse(
    @field:Schema(description = "끝난 축제가 있는 연도(최근 순)", example = "[2026, 2025]")
    val years: List<Int>,

    @field:Schema(description = "선택한 연도에서 끝난 축제가 있는 달(최근 순)", example = "[11, 10]")
    val months: List<Int>,

    @field:Schema(description = "이번 응답의 연도. 끝난 축제가 없으면 null", example = "2026")
    val year: Int?,

    @field:Schema(description = "이번 응답의 달. 끝난 축제가 없으면 null", example = "11")
    val month: Int?,

    @field:Schema(description = "선택한 달에 끝난 축제. 최근 끝난 순")
    val items: PageResponse<ExploreFestivalItem>,
) {
    companion object {
        fun from(past: ExplorePastFestivals<ExploreFestivalItem>) = ExplorePastFestivalResponse(
            years = past.years,
            months = past.months,
            year = past.year,
            month = past.month,
            items = past.items.toPageResponse(),
        )
    }
}
