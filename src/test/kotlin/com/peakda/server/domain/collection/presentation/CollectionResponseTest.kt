package com.peakda.server.domain.collection.presentation

import com.peakda.server.common.page.PageResponse
import com.peakda.server.domain.collection.application.CollectionFlowerRecordsView
import com.peakda.server.domain.collection.application.CollectionSummaryView
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.collection.presentation.response.CollectionFlowerRecordsResponse
import com.peakda.server.domain.collection.presentation.response.CollectionSummaryResponse
import com.peakda.server.domain.spot.application.LegacyReactionOverview
import com.peakda.server.domain.spot.application.PhotoView
import com.peakda.server.domain.spot.application.SpotRecordView
import com.peakda.server.domain.spot.application.SpotView
import com.peakda.server.domain.spot.application.UserView
import com.peakda.server.domain.spot.entity.BloomStage
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.entity.SpotType
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate

class CollectionResponseTest {

    @Test
    fun `도감 응답은 19칸을 계절 순으로 주고 수집한 칸만 표시한다`() {
        val response = CollectionSummaryResponse.from(
            CollectionSummaryView(42L, 2026, listOf(2026, 2025), setOf(CollectionFlower.CHERRY, CollectionFlower.MAPLE)),
        )

        assertThat(response.totalCount).isEqualTo(19)
        assertThat(response.collectedCount).isEqualTo(2)
        assertThat(response.items.map { it.flower }).isEqualTo(CollectionFlower.entries)
        assertThat(response.items.filter { it.collected }.map { it.flower })
            .containsExactly(CollectionFlower.CHERRY, CollectionFlower.MAPLE)
    }

    @Test
    fun `꽃별 기록 응답은 기록 수·첫 기록·대표 사진과 평년 절정 시기를 준다`() {
        val record = view(1024L, LocalDate.of(2026, 3, 28))
        val response = CollectionFlowerRecordsResponse.from(
            CollectionFlowerRecordsView(
                userId = 42L,
                flower = CollectionFlower.SUNFLOWER,
                year = 2026,
                years = listOf(2026),
                firstRecord = record,
                records = PageResponse(listOf(record), 0, 20, 1, 1, false),
            ),
        )

        assertThat(response.displayName).isEqualTo("해바라기")
        assertThat(response.typicalPeakFrom).isEqualTo("07-15")
        assertThat(response.typicalPeakTo).isEqualTo("08-31")
        assertThat(response.recordCount).isEqualTo(1)
        assertThat(response.firstRecord?.spotName).isEqualTo("진해 여좌천")
        assertThat(response.records.content.single().coverPhoto?.url).isEqualTo("https://cdn.example/1.webp")
        assertThat(response.records.content.single().bloomStage).isEqualTo(BloomStage.PEAK)
    }

    private fun view(id: Long, visitedDate: LocalDate) = SpotRecordView(
        id = id,
        spot = SpotView(11L, SpotType.LOCAL, "진해 여좌천", null, null),
        user = UserView(42L, "여행자", null),
        visitedDate = visitedDate,
        bloomStage = BloomStage.PEAK,
        memo = null,
        contentLink = null,
        plants = emptyList(),
        photos = listOf(
            PhotoView("records/1.webp", "https://cdn.example/1.webp", 0, mapOf("thumbnail" to "https://cdn.example/1-t.webp")),
            PhotoView("records/2.webp", "https://cdn.example/2.webp", 1, emptyMap()),
        ),
        status = SpotRecordStatus.PUBLISHED,
        publishedAt = Instant.parse("2026-03-28T09:00:00Z"),
        createdAt = Instant.parse("2026-03-28T09:00:00Z"),
        updatedAt = Instant.parse("2026-03-28T09:00:00Z"),
        legacyReactions = LegacyReactionOverview(emptyList(), emptySet()),
    )
}
