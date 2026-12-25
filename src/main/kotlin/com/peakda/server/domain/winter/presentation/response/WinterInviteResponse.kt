package com.peakda.server.domain.winter.presentation.response

import com.peakda.server.domain.winter.application.WinterInviteView
import com.peakda.server.domain.winter.entity.WinterMission
import com.peakda.server.domain.winter.entity.WinterType
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "받은 빙고 초대")
data class WinterInviteResponse(
    @field:Schema(description = "함께 칸", example = "together_test")
    val missionKey: WinterMission,

    @field:Schema(description = "초대한 사람")
    val inviter: Inviter,

    @field:Schema(description = "추천받은 명소. 취향 맞추기면 null", nullable = true)
    val spot: InvitedSpot?,
) {
    @Schema(name = "WinterInviteInviter", description = "초대한 사람")
    data class Inviter(
        @field:Schema(description = "닉네임", example = "예림")
        val nickname: String,
        @field:Schema(description = "겨울 유형. 테스트하지 않았으면 null", example = "cfm", nullable = true)
        val winterType: WinterType?,
    )

    @Schema(name = "WinterInviteSpot", description = "추천받은 명소")
    data class InvitedSpot(
        @field:Schema(description = "스팟 id", example = "100")
        val id: Long,
        @field:Schema(description = "이름", example = "간절곶")
        val name: String,
        @field:Schema(description = "주소. 없으면 null", nullable = true)
        val address: String?,
    )

    companion object {
        fun from(view: WinterInviteView): WinterInviteResponse = WinterInviteResponse(
            missionKey = view.mission,
            inviter = Inviter(view.inviterNickname, view.inviterWinterType),
            spot = view.spot?.let { InvitedSpot(it.id, it.name, it.address) },
        )
    }
}
