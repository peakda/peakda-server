package com.peakda.server.domain.spot.presentation.response

import com.peakda.server.domain.spot.application.WinterSpotView
import com.peakda.server.domain.spot.entity.WinterCategory
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "겨울 명소")
data class WinterSpotResponse(
    @field:Schema(description = "스팟 id", example = "100")
    val id: Long,

    @field:Schema(description = "스팟 이름", example = "간절곶")
    val name: String,

    @field:Schema(description = "주소. 없으면 null", example = "울산광역시 울주군 서생면", nullable = true)
    val address: String?,

    @field:Schema(description = "위도", example = "35.3594")
    val latitude: Double,

    @field:Schema(description = "경도", example = "129.3605")
    val longitude: Double,

    @field:Schema(description = "대표 이미지 URL. 없으면 null", nullable = true)
    val imageUrl: String?,

    @field:Schema(description = "겨울 명소 구분", example = "[\"SUNRISE\"]")
    val categories: List<WinterCategory>,
) {
    companion object {
        fun from(view: WinterSpotView): WinterSpotResponse = WinterSpotResponse(
            id = view.id,
            name = view.name,
            address = view.address,
            latitude = view.latitude,
            longitude = view.longitude,
            imageUrl = view.imageUrl,
            categories = view.categories,
        )
    }
}
