package com.peakda.server.domain.winter.presentation.request

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

@Schema(description = "개인정보 동의 문구 저장 요청")
data class SaveWinterConsentTextRequest(
    @field:NotBlank
    @field:Size(max = 100)
    @field:Schema(description = "제목", example = "개인정보 수집·이용 동의 (필수)")
    val title: String?,

    @field:NotBlank
    @field:Size(max = 2000)
    @field:Schema(description = "본문", example = "수집 항목: 인스타그램 아이디, 휴대폰 번호, 스토리 캡처")
    val body: String?,
)
