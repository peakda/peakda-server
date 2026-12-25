package com.peakda.server.domain.spot.presentation

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.common.page.toPageResponse
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.domain.spot.application.WinterSpotService
import com.peakda.server.domain.spot.entity.WinterCategory
import com.peakda.server.domain.spot.presentation.response.WinterSpotResponse
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/spots/winter")
class WinterSpotController(
    private val winterSpotService: WinterSpotService,
) : WinterSpotControllerDocs {

    override fun list(
        category: WinterCategory?,
        pageRequest: PageRequest,
    ): ResponseEntity<ApiResponse<PageResponse<WinterSpotResponse>>> {
        val response = winterSpotService
            .list(category, pageRequest.toPageable(Sort.by("name", "id")))
            .map(WinterSpotResponse::from)
            .toPageResponse()
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, response))
    }
}
