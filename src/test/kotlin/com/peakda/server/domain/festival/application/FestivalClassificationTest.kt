package com.peakda.server.domain.festival.application

import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.entity.FestivalTheme
import com.peakda.server.domain.seasonal.entity.BloomCategory
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class FestivalClassificationTest {

    @Test
    fun `트리와 일출은 이름과 상관없이 종류로 정한다`() {
        assertThat(FestivalClassification.of(FestivalKind.TREE, "벚꽃길 트리")).isEqualTo(FestivalClassification(FestivalTheme.TREE, null))
        assertThat(FestivalClassification.of(FestivalKind.SUNRISE, "해맞이")).isEqualTo(FestivalClassification(FestivalTheme.SUNRISE, null))
    }

    @Test
    fun `축제 이름에서 꽃을 찾으면 꽃 묶음과 꽃 종류다`() {
        assertThat(FestivalClassification.of(FestivalKind.FESTIVAL, "진해 군항제 벚꽃"))
            .isEqualTo(FestivalClassification(FestivalTheme.FLOWER, BloomCategory.CHERRY))
    }

    @Test
    fun `빛 눈 얼음 키워드로 묶음을 정한다`() {
        assertThat(FestivalClassification.of(FestivalKind.FESTIVAL, "서울 빛초롱").theme).isEqualTo(FestivalTheme.LIGHT)
        assertThat(FestivalClassification.of(FestivalKind.FESTIVAL, "남산 불빛 축제").theme).isEqualTo(FestivalTheme.LIGHT)
        assertThat(FestivalClassification.of(FestivalKind.FESTIVAL, "겨울 일루미네이션").theme).isEqualTo(FestivalTheme.LIGHT)
        assertThat(FestivalClassification.of(FestivalKind.FESTIVAL, "태백산 눈축제").theme).isEqualTo(FestivalTheme.SNOW)
        assertThat(FestivalClassification.of(FestivalKind.FESTIVAL, "얼음나라 화천").theme).isEqualTo(FestivalTheme.ICE)
        assertThat(FestivalClassification.of(FestivalKind.FESTIVAL, "인제 빙어축제").theme).isEqualTo(FestivalTheme.ICE)
    }

    @Test
    fun `꽃 이름과 빛 눈 얼음 키워드가 함께 있으면 꽃이다`() {
        assertThat(FestivalClassification.of(FestivalKind.FESTIVAL, "벚꽃 불빛 축제"))
            .isEqualTo(FestivalClassification(FestivalTheme.FLOWER, BloomCategory.CHERRY))
    }

    @Test
    fun `해당하는 키워드가 없으면 탐색에 나오지 않는다`() {
        assertThat(FestivalClassification.of(FestivalKind.FESTIVAL, "국제 마라톤 대회")).isEqualTo(FestivalClassification(null, null))
    }
}
