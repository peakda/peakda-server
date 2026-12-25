package com.peakda.server.domain.spot.presentation.request

import com.peakda.server.domain.spot.entity.WinterCategory
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

@Schema(description = "관리자 겨울 명소 구분 변경 요청")
data class UpdateSpotWinterCategoriesRequest(
    @field:NotNull
    @field:Schema(description = "지정할 구분 전체. 보낸 목록으로 바꾸고, 빈 배열이면 겨울 명소에서 뺀다", example = "[\"TREE\", \"WINTER\"]")
    val categories: Set<WinterCategory>?,

    @field:Size(max = 500)
    @field:Schema(description = "감사 로그에 남길 사유. 없으면 null", nullable = true)
    val memo: String? = null,
)
