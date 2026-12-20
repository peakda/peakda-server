package com.peakda.server.domain.notification.application

import com.peakda.server.domain.collection.entity.CollectionFlower
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class FlowerAlertMessageTest {

    @Test
    fun `꽃 이름의 받침에 맞춰 이 또는 가를 붙인다`() {
        assertThat(FlowerAlertMessage.title(CollectionFlower.CHERRY)).isEqualTo("벚꽃이 피기 시작했어요 🌸")
        assertThat(FlowerAlertMessage.title(CollectionFlower.PLUM)).isEqualTo("매화가 피기 시작했어요 🌸")
        assertThat(FlowerAlertMessage.title(CollectionFlower.CHRISTMAS_TREE)).isEqualTo("트리 명소가 피기 시작했어요 🌸")
    }

    @Test
    fun `본문은 꽃 이름을 넣은 이번 시즌 첫 기록 안내다`() {
        assertThat(FlowerAlertMessage.body(CollectionFlower.MAPLE))
            .isEqualTo("이번 시즌 첫 단풍 기록이 올라왔어요. 지금 보러 가볼까요?")
    }
}
