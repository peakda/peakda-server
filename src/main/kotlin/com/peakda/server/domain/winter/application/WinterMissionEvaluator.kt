package com.peakda.server.domain.winter.application

import com.peakda.server.domain.spot.application.WinterSpotService
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.entity.WinterCategory
import com.peakda.server.domain.spot.repository.SpotFavoriteRepository
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import com.peakda.server.domain.winter.entity.WinterMission
import com.peakda.server.domain.winter.repository.WinterTestResultRepository
import org.springframework.stereotype.Component

/** 저장된 테스트 결과·찜·기록으로 혼자 채우는 칸을 판정한다. */
@Component
class WinterMissionEvaluator(
    private val testResultRepository: WinterTestResultRepository,
    private val spotFavoriteRepository: SpotFavoriteRepository,
    private val spotRecordRepository: SpotRecordRepository,
    private val winterSpotService: WinterSpotService,
    private val properties: WinterEventProperties,
) {

    fun evaluateAll(userId: Long): Set<WinterMission> = buildSet {
        if (testResultRepository.existsByUserId(userId)) add(WinterMission.WINTER_TEST)
        addAll(evaluateFavorites(userId))
        addAll(evaluateRecords(userId))
    }

    fun evaluateFavorites(userId: Long): Set<WinterMission> {
        val spotIds = spotFavoriteRepository.findSpotIdsByUserIdCreatedSince(userId, properties.backfillFrom)
        return if (winterSpotService.categoriesOf(spotIds).isEmpty()) emptySet() else setOf(WinterMission.SAVE_SPOT)
    }

    fun evaluateRecords(userId: Long): Set<WinterMission> {
        val spotIds = spotRecordRepository
            .findDistinctSpotIdsPublishedSince(userId, SpotRecordStatus.PUBLISHED, properties.backfillFrom)
        val categoriesBySpot = winterSpotService.categoriesOf(spotIds)
        if (categoriesBySpot.isEmpty()) return emptySet()
        return buildSet {
            add(WinterMission.RECORD_WINTER)
            if (categoriesBySpot.size >= 2) add(WinterMission.RECORD_TWO_SPOTS)
            categoriesBySpot.values.flatten().mapNotNullTo(this) { it.recordMission() }
        }
    }

    private fun WinterCategory.recordMission(): WinterMission? = when (this) {
        WinterCategory.TREE -> WinterMission.RECORD_TREE
        WinterCategory.SNOW -> WinterMission.RECORD_SNOW
        WinterCategory.SUNRISE -> WinterMission.RECORD_SUNRISE
        WinterCategory.WINTER -> null
    }
}
