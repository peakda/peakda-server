package com.peakda.server.domain.festival.landmark.presentation.response

import com.peakda.server.domain.festival.landmark.application.LandmarkAdminCountsView
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "관리자 명소 목록 빠른 필터 건수")
data class LandmarkAdminCountsResponse(
    @field:Schema(description = "재확인 필요 명소 수", example = "1")
    val recheck: Long,

    @field:Schema(description = "종료 임박 명소 수", example = "1")
    val endingSoon: Long,
) {
    companion object {
        fun from(view: LandmarkAdminCountsView): LandmarkAdminCountsResponse = LandmarkAdminCountsResponse(
            recheck = view.recheck,
            endingSoon = view.endingSoon,
        )
    }
}
