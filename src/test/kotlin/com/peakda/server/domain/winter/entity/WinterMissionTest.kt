package com.peakda.server.domain.winter.entity

import com.peakda.server.domain.winter.entity.WinterMission.RECORD_SNOW
import com.peakda.server.domain.winter.entity.WinterMission.RECORD_TREE
import com.peakda.server.domain.winter.entity.WinterMission.RECORD_TWO_SPOTS
import com.peakda.server.domain.winter.entity.WinterMission.RECORD_WINTER
import com.peakda.server.domain.winter.entity.WinterMission.SAVE_SPOT
import com.peakda.server.domain.winter.entity.WinterMission.TOGETHER_TEST
import com.peakda.server.domain.winter.entity.WinterMission.WINTER_TEST
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class WinterMissionTest {

    @Test
    fun `가로 세로 대각선 여덟 줄을 센다`() {
        assertThat(WinterMission.countLines(emptySet())).isZero()
        assertThat(WinterMission.countLines(setOf(WINTER_TEST, SAVE_SPOT))).isZero()
        assertThat(WinterMission.countLines(setOf(WINTER_TEST, SAVE_SPOT, TOGETHER_TEST))).isEqualTo(1)
        assertThat(WinterMission.countLines(setOf(WINTER_TEST, RECORD_WINTER, RECORD_TWO_SPOTS))).isEqualTo(1)
        assertThat(WinterMission.countLines(setOf(TOGETHER_TEST, RECORD_WINTER, RECORD_SNOW))).isEqualTo(1)
        assertThat(WinterMission.countLines(setOf(TOGETHER_TEST, RECORD_TREE, RECORD_TWO_SPOTS))).isEqualTo(1)
        assertThat(WinterMission.countLines(WinterMission.entries.toSet())).isEqualTo(8)
    }

    @Test
    fun `칸 순서와 이름은 화면과 약속한 값이다`() {
        assertThat(WinterMission.entries.map { it.key }).containsExactly(
            "wintertest", "save_spot", "together_test", "together_recommend", "record_winter",
            "record_tree", "record_snow", "record_sunrise", "record_two_spots",
        )
    }
}
