package com.peakda.server.domain.spot.application

data class SpotRecordPhotoBackfillResult(
    val scanned: Int,
    val updated: Int,
    val failed: Int,
    val remaining: Long,
)
