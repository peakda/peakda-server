package com.peakda.server.domain.winter.application

import com.peakda.server.domain.winter.entity.WinterType
import java.time.Instant

data class WinterTestResultView(
    val winterType: WinterType,
    val testedAt: Instant,
    val togetherCompleted: Boolean,
    val bingo: WinterBingoView?,
)
