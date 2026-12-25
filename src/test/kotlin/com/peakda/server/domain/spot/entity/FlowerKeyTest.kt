package com.peakda.server.domain.spot.entity

import com.peakda.server.domain.collection.entity.CollectionFlower
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class FlowerKeyTest {

    @Test
    fun `도감 19종은 같은 이름의 꽃 키가 있다`() {
        CollectionFlower.entries.forEach { flower ->
            assertThat(FlowerKey.of(flower).name).isEqualTo(flower.name)
        }
        assertThat(FlowerKey.entries).hasSize(CollectionFlower.entries.size + 21)
    }

    @Test
    fun `식물의 꽃 키는 따로 지정한 값이 도감 항목보다 앞선다`() {
        val cherry = plant(collectionFlower = CollectionFlower.CHERRY)
        val doubleCherry = plant(collectionFlower = CollectionFlower.CHERRY, flowerKey = FlowerKey.DOUBLE_CHERRY)
        val reed = plant(flowerKey = FlowerKey.REED)
        val unknown = plant()

        assertThat(cherry.resolvedFlowerKey).isEqualTo(FlowerKey.CHERRY)
        assertThat(doubleCherry.resolvedFlowerKey).isEqualTo(FlowerKey.DOUBLE_CHERRY)
        assertThat(reed.resolvedFlowerKey).isEqualTo(FlowerKey.REED)
        assertThat(unknown.resolvedFlowerKey).isNull()
    }

    private fun plant(collectionFlower: CollectionFlower? = null, flowerKey: FlowerKey? = null) = Plant(
        name = "식물",
        status = PlantStatus.ACTIVE,
        collectionFlower = collectionFlower,
        flowerKey = flowerKey,
    )
}
