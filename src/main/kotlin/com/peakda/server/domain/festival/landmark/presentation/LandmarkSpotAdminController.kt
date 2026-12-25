package com.peakda.server.domain.festival.landmark.presentation

import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.festival.landmark.application.LandmarkSpotService
import com.peakda.server.domain.festival.landmark.presentation.request.LinkLandmarkSpotRequest
import com.peakda.server.domain.festival.landmark.presentation.response.LandmarkSpotResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/landmarks/{festivalId}/spot")
class LandmarkSpotAdminController(
    private val landmarkSpotService: LandmarkSpotService,
) : LandmarkSpotAdminControllerDocs {

    override fun link(
        principal: PrincipalDetails,
        festivalId: Long,
        request: LinkLandmarkSpotRequest,
    ): ResponseEntity<ApiResponse<LandmarkSpotResponse>> =
        ok(landmarkSpotService.link(adminId(principal), festivalId, requireNotNull(request.spotId)))

    override fun create(principal: PrincipalDetails, festivalId: Long): ResponseEntity<ApiResponse<LandmarkSpotResponse>> =
        ok(landmarkSpotService.create(adminId(principal), festivalId))

    override fun unlink(principal: PrincipalDetails, festivalId: Long): ResponseEntity<ApiResponse<Unit>> {
        landmarkSpotService.unlink(adminId(principal), festivalId)
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK))
    }

    private fun ok(spotId: Long): ResponseEntity<ApiResponse<LandmarkSpotResponse>> =
        ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, LandmarkSpotResponse(spotId)))

    private fun adminId(principal: PrincipalDetails): Long = requireNotNull(principal.getUser().id)
}
