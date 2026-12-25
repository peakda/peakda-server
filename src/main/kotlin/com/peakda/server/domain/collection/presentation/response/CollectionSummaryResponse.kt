package com.peakda.server.domain.collection.presentation.response

import com.peakda.server.domain.collection.application.CollectionSummaryView
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.collection.entity.CollectionSeason
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "사용자의 한 해 계절 도감(SCR-024·024h·j·k)")
data class CollectionSummaryResponse(
    @field:Schema(description = "도감 주인 사용자 id", example = "42")
    val userId: Long,

    @field:Schema(description = "조회한 연도", example = "2026")
    val year: Int,

    @field:Schema(description = "연도 칩. 게시 기록이 있는 방문 연도와 올해를 최신순으로", example = "[2026, 2025, 2024]")
    val years: List<Int>,

    @field:Schema(description = "그 해 채운 꽃 수", example = "6")
    val collectedCount: Int,

    @field:Schema(description = "도감 전체 꽃 수", example = "19")
    val totalCount: Int,

    @field:Schema(description = "도감 칸. 계절 순 고정 순서")
    val items: List<Item>,
) {
    @Schema(name = "CollectionItem", description = "도감 칸")
    data class Item(
        @field:Schema(description = "꽃 키", example = "CHERRY")
        val flower: CollectionFlower,

        @field:Schema(description = "꽃 표시명", example = "벚꽃")
        val displayName: String,

        @field:Schema(description = "도감 계절 구역", example = "SPRING")
        val season: CollectionSeason,

        @field:Schema(description = "그 해 수집 여부", example = "true")
        val collected: Boolean,
    )

    companion object {
        fun from(view: CollectionSummaryView): CollectionSummaryResponse = CollectionSummaryResponse(
            userId = view.userId,
            year = view.year,
            years = view.years,
            collectedCount = view.collected.size,
            totalCount = CollectionFlower.entries.size,
            items = CollectionFlower.entries.map { flower ->
                Item(flower, flower.displayName, flower.season, flower in view.collected)
            },
        )
    }
}
