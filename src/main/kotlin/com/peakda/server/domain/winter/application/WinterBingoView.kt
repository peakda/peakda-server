package com.peakda.server.domain.winter.application

import com.peakda.server.domain.winter.entity.WinterMission
import com.peakda.server.domain.winter.entity.WinterTogetherRole
import com.peakda.server.domain.winter.entity.WinterType
import java.time.Instant

data class WinterBingoView(
    val startedAt: Instant,
    val endsAt: Instant,
    val completed: List<CompletedMission>,
    val waiting: List<WinterMission>,
    val seenLineCount: Int,
    val togetherNotice: TogetherNotice?,
) {
    data class CompletedMission(val mission: WinterMission, val completedAt: Instant, val partner: Partner?)
    data class Partner(val nickname: String?, val winterType: WinterType?)
    data class TogetherNotice(val mission: WinterMission, val role: WinterTogetherRole)
}
