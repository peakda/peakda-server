package com.peakda.server.domain.collection.presentation.response

import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.collection.entity.CollectionSeason
import io.swagger.v3.oas.annotations.media.Schema
import java.time.MonthDay
import java.time.format.DateTimeFormatter

@Schema(description = "계절 도감·피드 꽃 필터 항목")
data class CollectionFlowerResponse(
    @field:Schema(description = "꽃 키", example = "CHERRY")
    val flower: CollectionFlower,

    @field:Schema(description = "꽃 표시명", example = "벚꽃")
    val displayName: String,

    @field:Schema(description = "도감 계절 구역", example = "SPRING")
    val season: CollectionSeason,

    @field:Schema(description = "평년 절정 시작(MM-dd). 평년 데이터가 없는 꽃은 null", example = "03-25", nullable = true)
    val typicalPeakFrom: String?,

    @field:Schema(description = "평년 절정 끝(MM-dd). 시작보다 이르면 해를 넘긴다. 없으면 null", example = "04-15", nullable = true)
    val typicalPeakTo: String?,
) {
    companion object {
        private val MONTH_DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd")

        fun format(monthDay: MonthDay?): String? = monthDay?.format(MONTH_DAY)

        fun from(flower: CollectionFlower): CollectionFlowerResponse = CollectionFlowerResponse(
            flower = flower,
            displayName = flower.displayName,
            season = flower.season,
            typicalPeakFrom = format(flower.typicalPeakRange?.from),
            typicalPeakTo = format(flower.typicalPeakRange?.to),
        )
    }
}
