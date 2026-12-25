package com.peakda.server.domain.winter.presentation.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "운영자가 고칠 수 있는 겨울 이벤트 문구")
data class WinterTextsResponse(
    @field:Schema(description = "푸시 문구")
    val pushMessages: List<WinterPushMessageResponse>,

    @field:Schema(description = "지금 쓰는 개인정보 동의 문구")
    val consent: WinterConsentTextResponse,
)
