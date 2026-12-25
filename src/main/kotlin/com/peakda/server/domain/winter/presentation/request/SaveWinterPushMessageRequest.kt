package com.peakda.server.domain.winter.presentation.request

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

@Schema(description = "겨울 이벤트 푸시 문구 수정 요청")
data class SaveWinterPushMessageRequest(
    @field:NotBlank
    @field:Size(max = 50)
    @field:Schema(description = "제목", example = "겨울 빙고 첫 줄 완성")
    val title: String?,

    @field:NotBlank
    @field:Size(max = 200)
    @field:Schema(description = "본문", example = "한 줄을 채웠어요. 남은 칸도 채워 보세요.")
    val body: String?,
)
