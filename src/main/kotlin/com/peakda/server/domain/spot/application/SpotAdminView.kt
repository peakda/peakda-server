package com.peakda.server.domain.spot.application

import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.entity.WinterCategory

/**
 * 관리자 명소 노출 관리 목록·변경 결과. 명소형 스팟은 연결 명소의 관광공사 분류를 함께 보여 준다.
 * [categoryExcluded] 는 그 분류가 제외 분류 설정에 들어 있는지다(사용자 장소는 false).
 */
data class SpotAdminView(
    val id: Long,
    val type: SpotType,
    val name: String,
    val address: String?,
    val visible: Boolean,
    val hiddenByAdmin: Boolean,
    val attractionId: Long?,
    val contentTypeCode: String?,
    val categoryCodes: List<String>,
    val categoryExcluded: Boolean,
    val winterCategories: List<WinterCategory> = emptyList(),
)
