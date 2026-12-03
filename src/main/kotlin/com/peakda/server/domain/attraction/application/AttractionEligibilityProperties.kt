package com.peakda.server.domain.attraction.application

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * 서비스(Spot 노출·지도 핀·꽃 태깅) 대상 명소 기준. 수집 범위와는 별개다.
 *
 * [eligibleContentTypes] 는 TourAPI contentTypeId, [excludedCategoryCodes] 는 그중에서도 뺄 관광공사 분류체계(lclsSystm)
 * 소분류 코드다. 관광지(12)로 등록된 일반 업체처럼 유형만으로 걸러지지 않는 분류를 운영에서 지정한다.
 */
@ConfigurationProperties(prefix = "peakda.attraction")
data class AttractionEligibilityProperties(
    val eligibleContentTypes: Set<String> = setOf("12"),
    val excludedCategoryCodes: Set<String> = emptySet(),
) {
    fun isEligible(contentTypeCode: String?, categoryCode: String?): Boolean =
        contentTypeCode in eligibleContentTypes && (categoryCode == null || categoryCode !in excludedCategoryCodes)
}
