package com.peakda.server.domain.festival.application

import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.entity.FestivalSource
import java.time.Instant
import java.time.LocalDate

/** 관리자 축제 목록의 한 행. 에디토리얼이 없으면 [editorialStatus]·[pinnedAt] 이 null 이다. */
data class FestivalAdminSummaryView(
    val id: Long,
    val source: FestivalSource,
    val kind: FestivalKind,
    val name: String,
    val venue: String,
    val startsOn: LocalDate?,
    val endsOn: LocalDate?,
    val phase: FestivalPhase?,
    val hasEditorial: Boolean,
    val editorialStatus: FestivalEditorialStatus?,
    val pinnedAt: Instant?,
)
