package com.peakda.server.domain.festival.landmark.presentation

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.common.page.toPageResponse
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.application.LandmarkAdminFilter
import com.peakda.server.domain.festival.landmark.application.LandmarkAdminService
import com.peakda.server.domain.festival.landmark.presentation.request.SaveLandmarkRequest
import com.peakda.server.domain.festival.landmark.presentation.response.LandmarkAdminCountsResponse
import com.peakda.server.domain.festival.landmark.presentation.response.LandmarkAdminDetailResponse
import com.peakda.server.domain.festival.landmark.presentation.response.LandmarkAdminSummaryResponse
import com.peakda.server.domain.festival.landmark.presentation.response.LandmarkDuplicateResponse
import com.peakda.server.domain.festival.landmark.presentation.response.LandmarkTourApiPrefillResponse
import com.peakda.server.domain.festival.presentation.response.FestivalIdResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.time.ZoneId

@RestController
@RequestMapping("/api/admin/landmarks")
class LandmarkAdminController(
    private val landmarkAdminService: LandmarkAdminService,
) : LandmarkAdminControllerDocs {

    override fun list(
        query: String?,
        kind: FestivalKind?,
        status: FestivalEditorialStatus?,
        filter: LandmarkAdminFilter?,
        pageRequest: PageRequest,
    ): ResponseEntity<ApiResponse<PageResponse<LandmarkAdminSummaryResponse>>> {
        val response = landmarkAdminService
            .list(query, kind, status, filter, today(), pageRequest.toPageable())
            .map(LandmarkAdminSummaryResponse::from)
            .toPageResponse()
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, response))
    }

    override fun counts(): ResponseEntity<ApiResponse<LandmarkAdminCountsResponse>> =
        ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, LandmarkAdminCountsResponse.from(landmarkAdminService.counts(today()))))

    override fun duplicates(
        name: String,
        latitude: Double,
        longitude: Double,
        excludeFestivalId: Long?,
    ): ResponseEntity<ApiResponse<List<LandmarkDuplicateResponse>>> {
        val response = landmarkAdminService.duplicates(name, latitude, longitude, excludeFestivalId)
            .map(LandmarkDuplicateResponse::from)
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, response))
    }

    override fun tourApiPrefill(contentId: String): ResponseEntity<ApiResponse<LandmarkTourApiPrefillResponse>> =
        ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, LandmarkTourApiPrefillResponse.from(landmarkAdminService.tourApiPrefill(contentId))))

    override fun detail(festivalId: Long): ResponseEntity<ApiResponse<LandmarkAdminDetailResponse>> =
        ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, LandmarkAdminDetailResponse.from(landmarkAdminService.detail(festivalId))))

    override fun create(
        principal: PrincipalDetails,
        request: SaveLandmarkRequest,
    ): ResponseEntity<ApiResponse<FestivalIdResponse>> {
        val festivalId = landmarkAdminService.create(adminId(principal), request.toCommand(), today())
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success(HttpStatus.CREATED, FestivalIdResponse(festivalId)))
    }

    override fun update(
        principal: PrincipalDetails,
        festivalId: Long,
        request: SaveLandmarkRequest,
    ): ResponseEntity<ApiResponse<Unit>> {
        landmarkAdminService.update(adminId(principal), festivalId, request.toCommand(), today())
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK))
    }

    override fun publish(principal: PrincipalDetails, festivalId: Long): ResponseEntity<ApiResponse<Unit>> {
        landmarkAdminService.publish(adminId(principal), festivalId)
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK))
    }

    override fun unpublish(principal: PrincipalDetails, festivalId: Long): ResponseEntity<ApiResponse<Unit>> {
        landmarkAdminService.unpublish(adminId(principal), festivalId)
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK))
    }

    private fun adminId(principal: PrincipalDetails): Long = requireNotNull(principal.getUser().id)

    private fun today(): LocalDate = LocalDate.now(KST)

    companion object {
        private val KST = ZoneId.of("Asia/Seoul")
    }
}
