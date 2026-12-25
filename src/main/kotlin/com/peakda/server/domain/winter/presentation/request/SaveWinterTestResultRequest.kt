package com.peakda.server.domain.winter.presentation.request

import com.peakda.server.domain.winter.entity.WinterType
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotNull
import java.time.Instant

@Schema(description = "겨울 취향 테스트 결과 저장 요청")
data class SaveWinterTestResultRequest(
    @field:NotNull
    @field:Schema(description = "겨울 유형", example = "cfm")
    val winterType: WinterType?,

    @field:Schema(description = "테스트를 마친 시각. 계정에 저장된 시각보다 새로울 때만 바꾼다. 없으면 저장된 결과가 없을 때만 저장한다", example = "2026-12-24T00:00:00Z", nullable = true)
    val testedAt: Instant? = null,

    @field:Schema(description = "친구 초대 코드. 잘못된 코드여도 결과는 저장한다", nullable = true)
    val inviteCode: String? = null,
)
