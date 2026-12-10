package com.peakda.server.domain.cardnews.presentation.response

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "저장한 카드뉴스 id")
data class CardNewsIdResponse(
    @field:Schema(description = "카드뉴스 id", example = "12")
    val id: Long,
)
