package com.peakda.server.domain.cardnews.presentation.response

import com.peakda.server.domain.cardnews.application.CardNewsSpotView
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "카드뉴스 장소 칩. 찜, 개화 상태는 상세에서 준다")
data class CardNewsChipResponse(
    @field:Schema(description = "칩 순서(1부터)", example = "1")
    val chipOrder: Int,

    @field:Schema(description = "명소 id", example = "100")
    val spotId: Long,

    @field:Schema(description = "명소 이름", example = "속초 엑스포 타워")
    val name: String,

    @field:Schema(description = "시·도 약칭과 시군구. 알 수 없으면 null", example = "강원 속초시")
    val region: String?,
) {
    companion object {
        fun from(view: CardNewsSpotView) = CardNewsChipResponse(view.link.chipOrder, view.link.spotId, view.spot.name, view.region)
    }
}
