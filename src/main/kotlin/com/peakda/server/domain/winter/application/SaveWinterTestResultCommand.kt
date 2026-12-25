package com.peakda.server.domain.winter.application

import com.peakda.server.domain.winter.entity.WinterType
import java.time.Instant

data class SaveWinterTestResultCommand(
    val userId: Long,
    val winterType: WinterType,
    val testedAt: Instant?,
    val inviteCode: String?,
)
