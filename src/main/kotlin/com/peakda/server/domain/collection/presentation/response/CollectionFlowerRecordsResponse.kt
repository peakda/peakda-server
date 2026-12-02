package com.peakda.server.domain.collection.presentation.response

import com.peakda.server.common.page.PageResponse
import com.peakda.server.domain.collection.application.CollectionFlowerRecordsView
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.spot.application.SpotRecordView
import com.peakda.server.domain.spot.entity.BloomStage
import io.swagger.v3.oas.annotations.media.Schema
import java.time.LocalDate

@Schema(description = "사용자의 한 해 꽃별 기록(SCR-024l·m)")
data class CollectionFlowerRecordsResponse(
    @field:Schema(description = "도감 주인 사용자 id", example = "42")
    val userId: Long,

    @field:Schema(description = "꽃 키", example = "CHERRY")
    val flower: CollectionFlower,

    @field:Schema(description = "꽃 표시명", example = "벚꽃")
    val displayName: String,

    @field:Schema(description = "평년 절정 시작(MM-dd). 기록 없음 화면의 '보통 ○월에 절정' 문구용. 없으면 null", example = "03-25", nullable = true)
    val typicalPeakFrom: String?,

    @field:Schema(description = "평년 절정 끝(MM-dd). 없으면 null", example = "04-15", nullable = true)
    val typicalPeakTo: String?,

    @field:Schema(description = "조회한 연도", example = "2026")
    val year: Int,

    @field:Schema(description = "연도 칩. 이 꽃 기록이 있는 방문 연도와 올해를 최신순으로", example = "[2026, 2025]")
    val years: List<Int>,

    @field:Schema(description = "그 해 이 꽃 기록 수", example = "4")
    val recordCount: Long,

    @field:Schema(description = "그 해 첫 기록(가장 이른 방문). 기록이 없으면 null", nullable = true)
    val firstRecord: Record?,

    @field:Schema(description = "그 해 이 꽃 기록. 방문일 최신순")
    val records: PageResponse<Record>,
) {
    @Schema(description = "꽃별 기록 그리드 항목")
    data class Record(
        @field:Schema(description = "기록 id", example = "1024")
        val id: Long,

        @field:Schema(description = "스팟 id", example = "11")
        val spotId: Long,

        @field:Schema(description = "스팟 이름", example = "진해 여좌천")
        val spotName: String,

        @field:Schema(description = "방문일", example = "2026-03-28")
        val visitedDate: LocalDate?,

        @field:Schema(description = "개화·단풍 상태", example = "PEAK", nullable = true)
        val bloomStage: BloomStage?,

        @field:Schema(description = "대표(첫 번째) 사진. 없으면 null", nullable = true)
        val coverPhoto: Photo?,
    )

    @Schema(description = "기록 사진")
    data class Photo(
        @field:Schema(description = "원본 사진 URL", example = "https://cdn.peakda.com/records/1024/main.webp")
        val url: String,

        @field:Schema(description = "용도별 사진 URL", example = """{"thumbnail":"https://cdn.peakda.com/records/1024/thumbnail.webp"}""")
        val variants: Map<String, String>,
    )

    companion object {
        fun from(view: CollectionFlowerRecordsView): CollectionFlowerRecordsResponse = CollectionFlowerRecordsResponse(
            userId = view.userId,
            flower = view.flower,
            displayName = view.flower.displayName,
            typicalPeakFrom = CollectionFlowerResponse.format(view.flower.typicalPeakRange?.from),
            typicalPeakTo = CollectionFlowerResponse.format(view.flower.typicalPeakRange?.to),
            year = view.year,
            years = view.years,
            recordCount = view.records.totalElements,
            firstRecord = view.firstRecord?.toRecord(),
            records = PageResponse(
                content = view.records.content.map { it.toRecord() },
                page = view.records.page,
                size = view.records.size,
                totalElements = view.records.totalElements,
                totalPages = view.records.totalPages,
                hasNext = view.records.hasNext,
            ),
        )

        private fun SpotRecordView.toRecord(): Record = Record(
            id = id,
            spotId = spot.id,
            spotName = spot.name,
            visitedDate = visitedDate,
            bloomStage = bloomStage,
            coverPhoto = photos.firstOrNull()?.let { Photo(it.url, it.variants) },
        )
    }
}
