package com.peakda.server.domain.winter.presentation.request

import com.peakda.server.domain.winter.entity.WinterMission
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotNull

@Schema(description = "빙고 친구 초대 코드 발급 요청")
data class IssueWinterInviteRequest(
    @field:NotNull
    @field:Schema(description = "함께 칸 (together_test, together_recommend)", example = "together_test")
    val missionKey: WinterMission?,

    @field:Schema(description = "추천할 겨울 명소의 스팟 id. together_recommend 일 때 필수", example = "100", nullable = true)
    val spotId: Long? = null,
)
