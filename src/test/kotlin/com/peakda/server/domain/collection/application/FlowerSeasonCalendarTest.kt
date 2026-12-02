package com.peakda.server.domain.collection.application

import com.peakda.server.domain.collection.entity.CollectionFlower
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.LocalDate

class FlowerSeasonCalendarTest {

    @Test
    fun `해를 넘기지 않는 꽃은 오늘과 관계없이 올해 기간이다`() {
        val expected = FlowerSeasonWindow(LocalDate.of(2026, 3, 25), LocalDate.of(2026, 4, 15))

        listOf(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 3, 25), LocalDate.of(2026, 4, 15), LocalDate.of(2026, 12, 31))
            .forEach { today ->
                assertThat(FlowerSeasonCalendar.currentSeason(CollectionFlower.CHERRY, today)).describedAs("$today").isEqualTo(expected)
            }
    }

    @Test
    fun `해를 넘기는 꽃은 연초 꼬리까지 작년에 시작한 기간이고 그 뒤로는 올해 시작하는 기간이다`() {
        val previous = FlowerSeasonWindow(LocalDate.of(2025, 12, 1), LocalDate.of(2026, 3, 15))
        val current = FlowerSeasonWindow(LocalDate.of(2026, 12, 1), LocalDate.of(2027, 3, 15))

        assertThat(FlowerSeasonCalendar.currentSeason(CollectionFlower.CAMELLIA, LocalDate.of(2026, 2, 1))).isEqualTo(previous)
        assertThat(FlowerSeasonCalendar.currentSeason(CollectionFlower.CAMELLIA, LocalDate.of(2026, 3, 15))).isEqualTo(previous)
        assertThat(FlowerSeasonCalendar.currentSeason(CollectionFlower.CAMELLIA, LocalDate.of(2026, 3, 16))).isEqualTo(current)
        assertThat(FlowerSeasonCalendar.currentSeason(CollectionFlower.CAMELLIA, LocalDate.of(2026, 12, 2))).isEqualTo(current)
    }

    @Test
    fun `기간 경계는 양 끝을 포함한다`() {
        val window = FlowerSeasonWindow(LocalDate.of(2026, 3, 25), LocalDate.of(2026, 4, 15))

        assertThat(LocalDate.of(2026, 3, 25) in window).isTrue()
        assertThat(LocalDate.of(2026, 4, 15) in window).isTrue()
        assertThat(LocalDate.of(2026, 3, 24) in window).isFalse()
        assertThat(LocalDate.of(2026, 4, 16) in window).isFalse()
    }

    @Test
    fun `평년 기간 데이터가 없는 꽃은 null 이다`() {
        val withoutData = CollectionFlower.entries.filter { it.typicalPeakRange == null }

        assertThat(withoutData).containsExactly(
            CollectionFlower.TULIP,
            CollectionFlower.BUCKWHEAT,
            CollectionFlower.GINKGO,
            CollectionFlower.CHRISTMAS_TREE,
        )
        withoutData.forEach { assertThat(FlowerSeasonCalendar.currentSeason(it, LocalDate.of(2026, 5, 1))).isNull() }
    }
}
