package com.peakda.server.domain.winter.presentation.response

import com.peakda.server.domain.winter.application.WinterTestResultView
import com.peakda.server.domain.winter.entity.WinterType
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(description = "겨울 취향 테스트 결과 저장 응답")
data class WinterTestResultResponse(
    @field:Schema(description = "계정에 저장된 겨울 유형", example = "cfm")
    val winterType: WinterType,

    @field:Schema(description = "계정에 저장된 테스트 시각", example = "2026-12-24T00:00:00Z")
    val testedAt: Instant,

    @field:Schema(description = "이번 저장으로 친구와 함께 칸을 채웠는지", example = "false")
    val togetherCompleted: Boolean,

    @field:Schema(description = "내 빙고판. 시작하지 않았으면 null", nullable = true)
    val bingo: WinterBingoResponse?,
) {
    companion object {
        fun from(view: WinterTestResultView): WinterTestResultResponse = WinterTestResultResponse(
            winterType = view.winterType,
            testedAt = view.testedAt,
            togetherCompleted = view.togetherCompleted,
            bingo = view.bingo?.let(WinterBingoResponse::from),
        )
    }
}
