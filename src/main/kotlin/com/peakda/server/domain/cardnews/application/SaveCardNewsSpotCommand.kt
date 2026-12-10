package com.peakda.server.domain.cardnews.application

import java.time.LocalDate

data class SaveCardNewsSpotCommand(
    val spotId: Long,
    val sourceNote: String?,
    val checkedOn: LocalDate?,
)
