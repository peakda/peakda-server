package com.peakda.server.domain.winter.presentation.response

import com.peakda.server.domain.winter.application.WinterInviteAcceptView
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "빙고 초대 수락 응답")
data class WinterInviteAcceptResponse(
    @field:Schema(description = "함께 칸을 채웠는지. 조건이 남았거나 본인 초대면 false", example = "true")
    val togetherCompleted: Boolean,

    @field:Schema(description = "내 빙고판. 시작하지 않았으면 null", nullable = true)
    val bingo: WinterBingoResponse?,
) {
    companion object {
        fun from(view: WinterInviteAcceptView): WinterInviteAcceptResponse =
            WinterInviteAcceptResponse(view.togetherCompleted, view.bingo?.let(WinterBingoResponse::from))
    }
}
