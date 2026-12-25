package com.peakda.server.domain.winter.application

data class WinterBingoProgressedEvent(val userId: Long, val filledCount: Int, val firstLine: Boolean, val allClear: Boolean)
