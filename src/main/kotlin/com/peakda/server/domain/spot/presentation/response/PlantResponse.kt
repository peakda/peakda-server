package com.peakda.server.domain.spot.presentation.response

import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.entity.Season
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "식물 응답 — 마스터 칩, 검색 결과, 제안 응답 공용")
data class PlantResponse(
    @field:Schema(description = "식물 PK", example = "4")
    val id: Long,
    @field:Schema(description = "식물 이름", example = "벚꽃")
    val name: String,
    @field:Schema(description = "식물 상태. 사용자에게 노출되는 식물은 항상 ACTIVE.", example = "ACTIVE")
    val status: PlantStatus,
    @field:Schema(
        description = "주개화 계절 셋. 사용자가 직접 추가한 식물은 비어있을 수 있다.",
        example = "[\"SPRING\"]",
    )
    val seasons: List<Season>,
    @field:Schema(
        description = "계절 도감·피드 꽃 필터 항목. 도감에 연결되지 않은 식물은 null",
        example = "CHERRY",
        nullable = true,
    )
    val collectionFlower: CollectionFlower? = null,
)
