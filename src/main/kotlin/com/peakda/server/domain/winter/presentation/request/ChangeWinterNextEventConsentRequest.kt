package com.peakda.server.domain.winter.presentation.request

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

@Schema(description = "다음 이벤트 소식 받기 동의 변경 요청")
data class ChangeWinterNextEventConsentRequest(
    @field:NotNull
    @field:Schema(description = "동의 여부", example = "true")
    val agreed: Boolean?,

    @field:NotBlank
    @field:Size(max = 30)
    @field:Schema(description = "화면에 보여 준 동의 문구의 버전", example = "v1")
    val consentVersion: String?,
)
