package com.peakda.server.domain.winter.application

import com.peakda.server.domain.winter.entity.WinterMission

data class WinterTogetherCompletedEvent(val inviterId: Long, val inviteeId: Long, val mission: WinterMission)
