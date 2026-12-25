package com.peakda.server.domain.winter.presentation.response

import com.peakda.server.domain.winter.entity.WinterConsentText
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(description = "쿠폰 응모의 개인정보 동의 문구")
data class WinterConsentTextResponse(
    @field:Schema(description = "문구 버전. 응모할 때 consentVersion 으로 그대로 보낸다", example = "v1")
    val version: String,

    @field:Schema(description = "체크박스 옆 문구", example = "개인정보 수집·이용 동의 (필수)")
    val title: String,

    @field:Schema(description = "안내 본문. 줄바꿈을 그대로 보여 준다", example = "수집 항목: 인스타그램 아이디, 휴대폰 번호, 스토리 캡처")
    val body: String,

    @field:Schema(description = "이 버전을 저장한 시각", example = "2026-12-25T03:00:00Z")
    val createdAt: Instant,
) {
    companion object {
        fun from(text: WinterConsentText): WinterConsentTextResponse =
            WinterConsentTextResponse(text.label, text.title, text.body, text.createdAt)
    }
}
