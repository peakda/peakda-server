package com.peakda.server.domain.winter.presentation.request

import com.peakda.server.domain.winter.entity.WinterMission
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Min

@Schema(description = "빙고 축하 화면 확인 요청")
data class MarkWinterNoticesSeenRequest(
    @field:Min(0)
    @field:Schema(description = "축하 화면을 본 줄 수. 실제 완성한 줄 수를 넘지 않게 저장한다", example = "1", nullable = true)
    val seenLineCount: Int? = null,

    @field:Schema(description = "완료 소식을 본 함께 칸", example = "together_test", nullable = true)
    val togetherMissionKey: WinterMission? = null,
)
