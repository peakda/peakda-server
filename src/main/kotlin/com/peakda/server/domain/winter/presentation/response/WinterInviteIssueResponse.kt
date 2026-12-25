package com.peakda.server.domain.winter.presentation.response

import com.peakda.server.domain.winter.entity.WinterInvite
import com.peakda.server.domain.winter.entity.WinterMission
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "빙고 친구 초대 코드")
data class WinterInviteIssueResponse(
    @field:Schema(description = "초대 코드", example = "q1Yz0mJ7Qh2v8K3nT5xW9A")
    val code: String,

    @field:Schema(description = "함께 칸", example = "together_test")
    val missionKey: WinterMission,

    @field:Schema(description = "추천한 명소의 스팟 id. 취향 맞추기면 null", nullable = true)
    val spotId: Long?,
) {
    companion object {
        fun from(invite: WinterInvite): WinterInviteIssueResponse =
            WinterInviteIssueResponse(invite.code, invite.mission, invite.spotId)
    }
}
