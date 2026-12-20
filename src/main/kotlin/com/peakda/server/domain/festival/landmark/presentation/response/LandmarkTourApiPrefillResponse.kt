package com.peakda.server.domain.festival.landmark.presentation.response

import com.peakda.server.domain.festival.landmark.application.LandmarkTourApiPrefillView
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "수집해 둔 TourAPI 관광지 정보로 채울 값. 관광공사가 비워 둔 값은 null")
data class LandmarkTourApiPrefillResponse(
    @field:Schema(description = "TourAPI contentid", example = "126439")
    val contentId: String,

    @field:Schema(description = "관광지 이름", example = "성산일출봉")
    val name: String,

    @field:Schema(description = "주소", example = "제주특별자치도 서귀포시 성산읍 일출로 284-12")
    val roadAddress: String?,

    @field:Schema(description = "위도", example = "33.4581")
    val latitude: Double?,

    @field:Schema(description = "경도", example = "126.9425")
    val longitude: Double?,

    @field:Schema(description = "운영 시간 원문", example = "07:00~20:00 (동절기 07:30~19:00)")
    val operatingHours: String?,

    @field:Schema(description = "쉬는 날 원문", example = "매월 첫째 월요일")
    val closedDays: String?,

    @field:Schema(description = "요금 원문", example = "성인 5,000원")
    val admissionFee: String?,

    @field:Schema(description = "주차 원문", example = "가능 (무료)")
    val parking: String?,
) {
    companion object {
        fun from(view: LandmarkTourApiPrefillView): LandmarkTourApiPrefillResponse = LandmarkTourApiPrefillResponse(
            contentId = view.contentId,
            name = view.name,
            roadAddress = view.roadAddress,
            latitude = view.latitude,
            longitude = view.longitude,
            operatingHours = view.operatingHours,
            closedDays = view.closedDays,
            admissionFee = view.admissionFee,
            parking = view.parking,
        )
    }
}
