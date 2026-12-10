package com.peakda.server.domain.explore.application

import org.springframework.data.domain.Page

data class ExplorePastFestivals<T>(
    val years: List<Int>,
    val months: List<Int>,
    val year: Int?,
    val month: Int?,
    val items: Page<T>,
)
