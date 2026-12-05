package com.peakda.server.domain.sunrise.presentation.response

import com.peakda.server.domain.sunrise.application.SunriseSpotListView
import io.swagger.v3.oas.annotations.media.Schema
import java.time.LocalDate

@Schema(description = "새해 일출 명소 목록")
data class SunriseSpotListResponse(
    @field:Schema(description = "기준 새해 첫날. 1월 1일 당일에는 그날, 그 밖에는 다음 해 1월 1일", example = "2027-01-01")
    val newYearDate: LocalDate,
    @field:Schema(description = "일출 명소. 새해 첫 해가 빠른 순")
    val spots: List<SunriseSpotResponse>,
) {
    companion object {
        fun from(view: SunriseSpotListView): SunriseSpotListResponse =
            SunriseSpotListResponse(newYearDate = view.newYearDate, spots = view.spots.map(SunriseSpotResponse::from))
    }
}
