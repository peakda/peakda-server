package com.peakda.server.domain.winter.presentation.response

import com.peakda.server.domain.winter.entity.WinterPushMessage
import com.peakda.server.domain.winter.entity.WinterPushMessageKey
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(description = "겨울 이벤트 푸시 문구")
data class WinterPushMessageResponse(
    @field:Schema(description = "보내는 상황", example = "TOGETHER_COMPLETED")
    val key: WinterPushMessageKey,

    @field:Schema(description = "제목", example = "함께 칸을 채웠어요")
    val title: String,

    @field:Schema(description = "본문", example = "{친구}님과 함께 겨울 빙고 칸을 채웠어요.")
    val body: String,

    @field:Schema(description = "본문에 쓸 수 있는 자리. 보낼 때 값으로 바뀐다. 없으면 null", example = "{친구}", nullable = true)
    val placeholder: String?,

    @field:Schema(description = "마지막 수정 시각", example = "2026-12-25T03:00:00Z")
    val updatedAt: Instant,
) {
    companion object {
        fun from(message: WinterPushMessage): WinterPushMessageResponse = WinterPushMessageResponse(
            key = message.key,
            title = message.title,
            body = message.body,
            placeholder = message.key.placeholder,
            updatedAt = message.updatedAt,
        )
    }
}
