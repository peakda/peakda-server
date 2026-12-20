package com.peakda.server.domain.spot.application

import java.time.LocalDate

data class SpotRecordPublishedEvent(
    val recordId: Long,
    val authorId: Long,
    val visitedDate: LocalDate,
    val plantIds: List<Long>,
)
