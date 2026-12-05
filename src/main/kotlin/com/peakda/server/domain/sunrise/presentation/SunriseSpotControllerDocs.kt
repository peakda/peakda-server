package com.peakda.server.domain.sunrise.presentation

import com.peakda.server.common.response.ApiResponse
import com.peakda.server.domain.sunrise.presentation.response.SunriseSpotListResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping

@Tag(name = "Sunrise", description = "새해 일출 이벤트 API")
interface SunriseSpotControllerDocs {

    @Operation(
        summary = "일출 명소 목록",
        description = "로그인 없이 조회한다. 관리자가 일출 명소로 등록한 곳 중 좌표가 있고 운영이 끝나지 않은 곳을 " +
            "새해 첫 해가 빠른 순으로 준다. 일출 시각은 서버가 좌표로 계산한 해수면 기준 값(분 단위)이고, " +
            "새해 첫 해 무렵 하늘은 단기예보라 새해 약 3일 전부터 채워진다.",
    )
    @GetMapping("/spots")
    fun spots(): ResponseEntity<ApiResponse<SunriseSpotListResponse>>
}
