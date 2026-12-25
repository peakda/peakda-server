package com.peakda.server.domain.festival.landmark.presentation.response

import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.application.LandmarkDuplicateView
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "이름이 겹치고 가까운 기존 명소")
data class LandmarkDuplicateResponse(
    @field:Schema(description = "명소(축제) id", example = "20886")
    val festivalId: Long,

    @field:Schema(description = "종류", example = "TREE")
    val kind: FestivalKind,

    @field:Schema(description = "명소 이름", example = "롯데백화점 본점")
    val name: String,

    @field:Schema(description = "입력 좌표와의 거리(m)", example = "35")
    val distanceMeters: Int,
) {
    companion object {
        fun from(view: LandmarkDuplicateView): LandmarkDuplicateResponse = LandmarkDuplicateResponse(
            festivalId = view.festivalId,
            kind = view.kind,
            name = view.name,
            distanceMeters = view.distanceMeters,
        )
    }
}
