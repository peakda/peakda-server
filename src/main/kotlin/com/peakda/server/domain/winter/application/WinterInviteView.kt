package com.peakda.server.domain.winter.application

import com.peakda.server.domain.winter.entity.WinterMission
import com.peakda.server.domain.winter.entity.WinterType

data class WinterInviteView(
    val mission: WinterMission,
    val inviterNickname: String,
    val inviterWinterType: WinterType?,
    val spot: InvitedSpot?,
) {
    data class InvitedSpot(val id: Long, val name: String, val address: String?)
}
