package com.peakda.server.domain.spot.presentation.request

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

@Schema(description = "관리자 명소 노출 변경 요청")
data class UpdateSpotVisibilityRequest(
    @field:NotNull
    @field:Schema(description = "true면 숨김, false면 숨김 해제", example = "true")
    val hidden: Boolean?,

    @field:Size(max = 500)
    @field:Schema(description = "감사 로그에 남길 사유. 없으면 null", example = "퍼스널컬러 업체로 명소 기준 밖", nullable = true)
    val memo: String? = null,
)
