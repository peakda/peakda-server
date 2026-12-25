package com.peakda.server.domain.spot.presentation.response

import com.peakda.server.domain.spot.application.SpotAdminView
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.entity.WinterCategory
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "관리자 명소 노출 관리 항목")
data class SpotAdminResponse(
    @field:Schema(description = "스팟 id", example = "5589")
    val id: Long,

    @field:Schema(description = "스팟 종류. ATTRACTION(관광공사 명소)·LOCAL(사용자 장소)", example = "ATTRACTION")
    val type: SpotType,

    @field:Schema(description = "스팟 이름", example = "코코리컬러 연희본점")
    val name: String,

    @field:Schema(description = "주소. 없으면 null", example = "서울특별시 서대문구 연희동", nullable = true)
    val address: String?,

    @field:Schema(description = "서비스 노출 여부(검색·탐색·찜 목록 등)", example = "true")
    val visible: Boolean,

    @field:Schema(description = "관리자가 숨겼는지", example = "false")
    val hiddenByAdmin: Boolean,

    @field:Schema(description = "연결 명소 id. 사용자 장소는 null", example = "5589", nullable = true)
    val attractionId: Long?,

    @field:Schema(description = "관광공사 콘텐츠 유형. 사용자 장소는 null", example = "12", nullable = true)
    val contentTypeCode: String?,

    @field:Schema(description = "관광공사 분류체계 대·중·소 코드. 없으면 빈 배열", example = "[\"EX\", \"EX07\", \"EX070200\"]")
    val categoryCodes: List<String>,

    @field:Schema(description = "소분류가 제외 분류 설정에 들어 있는지", example = "false")
    val categoryExcluded: Boolean,

    @field:Schema(description = "겨울 명소 구분. 겨울 명소가 아니면 빈 배열", example = "[\"TREE\"]")
    val winterCategories: List<WinterCategory>,
) {
    companion object {
        fun from(view: SpotAdminView): SpotAdminResponse = SpotAdminResponse(
            id = view.id,
            type = view.type,
            name = view.name,
            address = view.address,
            visible = view.visible,
            hiddenByAdmin = view.hiddenByAdmin,
            attractionId = view.attractionId,
            contentTypeCode = view.contentTypeCode,
            categoryCodes = view.categoryCodes,
            categoryExcluded = view.categoryExcluded,
            winterCategories = view.winterCategories,
        )
    }
}
