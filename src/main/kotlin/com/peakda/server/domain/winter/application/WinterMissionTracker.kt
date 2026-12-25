package com.peakda.server.domain.winter.application

import com.peakda.server.domain.spot.application.SpotMissionTracker
import com.peakda.server.domain.spot.application.WinterSpotService
import java.time.Clock
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
@Transactional
class WinterMissionTracker(
    private val winterSpotService: WinterSpotService,
    private val evaluator: WinterMissionEvaluator,
    private val recorder: WinterBingoRecorder,
    private val togetherService: WinterTogetherService,
    private val properties: WinterEventProperties,
    private val clock: Clock = Clock.systemUTC(),
) : SpotMissionTracker {

    override fun onFavoriteAdded(userId: Long, spotId: Long) {
        val now = clock.instant()
        if (properties.isEnded(now) || winterSpotService.categoriesOf(spotId).isEmpty()) return
        recorder.fill(userId, evaluator.evaluateFavorites(userId), now)
        togetherService.onFavoriteAdded(userId, spotId, now)
    }

    override fun onRecordPublished(userId: Long, spotId: Long): List<String> {
        val now = clock.instant()
        if (properties.isEnded(now) || winterSpotService.categoriesOf(spotId).isEmpty()) return emptyList()
        return recorder.fill(userId, evaluator.evaluateRecords(userId), now).map { it.key }
    }
}
