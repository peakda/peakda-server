package com.peakda.server.domain.sunrise.presentation

import com.peakda.server.common.response.ApiResponse
import com.peakda.server.domain.sunrise.application.SunriseSpotService
import com.peakda.server.domain.sunrise.presentation.response.SunriseSpotListResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/sunrise")
class SunriseSpotController(
    private val sunriseSpotService: SunriseSpotService,
) : SunriseSpotControllerDocs {

    override fun spots(): ResponseEntity<ApiResponse<SunriseSpotListResponse>> =
        ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, SunriseSpotListResponse.from(sunriseSpotService.list())))
}
