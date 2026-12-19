package com.peakda.server.domain.spot.application

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.spot.entity.FlowerKey
import com.peakda.server.domain.spot.entity.Plant
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.repository.PlantRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Transactional

class PlantAdminFlowerKeyTest : IntegrationTestSupport() {

    @Autowired
    lateinit var plantAdminService: PlantAdminService

    @Autowired
    lateinit var plantRepository: PlantRepository

    @Test
    @Transactional
    fun `관리자는 도감 항목과 따로 꽃 색 키를 지정하고 비울 수 있다`() {
        val plantId = requireNotNull(
            plantRepository.saveAndFlush(
                Plant(name = "꽃색키 테스트 겹벚꽃", status = PlantStatus.ACTIVE, collectionFlower = CollectionFlower.CHERRY),
            ).id,
        )

        val assigned = plantAdminService.update(1L, plantId, UpdatePlantCommand(flowerKey = FlowerKey.DOUBLE_CHERRY))
        val untouched = plantAdminService.update(1L, plantId, UpdatePlantCommand(sortOrder = 3))
        val cleared = plantAdminService.update(1L, plantId, UpdatePlantCommand(clearFlowerKey = true))

        assertThat(assigned.flowerKey).isEqualTo(FlowerKey.DOUBLE_CHERRY)
        assertThat(assigned.collectionFlower).isEqualTo(CollectionFlower.CHERRY)
        assertThat(untouched.flowerKey).isEqualTo(FlowerKey.DOUBLE_CHERRY)
        assertThat(cleared.flowerKey).isNull()
        assertThat(plantRepository.findById(plantId).orElseThrow().resolvedFlowerKey).isEqualTo(FlowerKey.CHERRY)
    }

    @Test
    @Transactional
    fun `모든 꽃 키를 DB 제약이 받아들인다`() {
        val saved = plantRepository.saveAllAndFlush(
            FlowerKey.entries.map { Plant(name = "꽃색키 제약 $it", status = PlantStatus.ACTIVE, flowerKey = it) },
        )

        assertThat(saved.map { it.flowerKey }).containsExactlyElementsOf(FlowerKey.entries)
    }
}
