package com.peakda.server.domain.spot.application

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.attraction.entity.Attraction
import com.peakda.server.domain.attraction.repository.AttractionRepository
import com.peakda.server.domain.seasonal.repository.AttractionBloomRepository
import com.peakda.server.domain.seasonal.repository.AttractionBloomUpsertCommand
import com.peakda.server.domain.spot.entity.BloomInput
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.entity.WinterCategory
import com.peakda.server.domain.spot.repository.SpotRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Transactional

@Transactional
class BloomInputTest : IntegrationTestSupport() {

    @Autowired lateinit var winterSpotService: WinterSpotService
    @Autowired lateinit var spotAdminService: SpotAdminService
    @Autowired lateinit var attractionRepository: AttractionRepository
    @Autowired lateinit var attractionBloomRepository: AttractionBloomRepository
    @Autowired lateinit var spotRepository: SpotRepository

    @Test
    fun `꽃만 보는 명소는 필수, 눈과 단풍을 함께 보는 명소는 선택, 눈만 보는 명소는 입력 없음이다`() {
        assertThat(bloomInputOf(maple = true)).isEqualTo(BloomInput.REQUIRED)
        assertThat(bloomInputOf(maple = true, WinterCategory.WINTER)).isEqualTo(BloomInput.REQUIRED)
        assertThat(bloomInputOf(maple = true, WinterCategory.SNOW)).isEqualTo(BloomInput.OPTIONAL)
        assertThat(bloomInputOf(maple = false, WinterCategory.SNOW)).isEqualTo(BloomInput.NONE)
        assertThat(bloomInputOf(maple = false)).isEqualTo(BloomInput.REQUIRED)
    }

    @Test
    fun `관광지가 아닌 눈 명소는 입력 없음이다`() {
        val spot = spotRepository.save(Spot(type = SpotType.LOCAL, name = "동네 언덕", latitude = 37.5, longitude = 127.0))
        spotAdminService.updateWinterCategories(ADMIN_ID, spot.id!!, setOf(WinterCategory.SNOW), null)

        assertThat(winterSpotService.bloomInputOf(spot)).isEqualTo(BloomInput.NONE)
    }

    private var sequence = 0

    private fun bloomInputOf(maple: Boolean, vararg categories: WinterCategory): BloomInput {
        val attraction = attractionRepository.save(
            Attraction(tourApiContentId = "BLI-${sequence++}", title = "내장사", contentTypeCode = "12", latitude = 35.4, longitude = 126.8),
        )
        if (maple) attractionBloomRepository.upsert(AttractionBloomUpsertCommand(attraction.id!!, "MAPLE", "KEYWORD", 0.9, "keyword:단풍"))
        val spot = spotRepository.save(
            Spot(type = SpotType.ATTRACTION, attractionId = attraction.id, name = "내장사", latitude = 35.4, longitude = 126.8),
        )
        spotAdminService.updateWinterCategories(ADMIN_ID, spot.id!!, categories.toSet(), null)
        return winterSpotService.bloomInputOf(spot)
    }

    companion object {
        private const val ADMIN_ID = 1L
    }
}
