package com.peakda.server.domain.spot.presentation

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.common.page.toPageResponse
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.spot.application.SpotAdminService
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.entity.WinterCategory
import com.peakda.server.domain.spot.presentation.request.UpdateSpotVisibilityRequest
import com.peakda.server.domain.spot.presentation.request.UpdateSpotWinterCategoriesRequest
import com.peakda.server.domain.spot.presentation.response.SpotAdminResponse
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/spots")
class SpotAdminController(
    private val spotAdminService: SpotAdminService,
) : SpotAdminControllerDocs {

    override fun list(
        q: String?,
        type: SpotType?,
        hiddenByAdmin: Boolean?,
        winterCategory: WinterCategory?,
        pageRequest: PageRequest,
    ): ResponseEntity<ApiResponse<PageResponse<SpotAdminResponse>>> {
        val response = spotAdminService
            .list(q, type, hiddenByAdmin, winterCategory, pageRequest.toPageable(Sort.by(Sort.Direction.DESC, "id")))
            .map(SpotAdminResponse::from)
            .toPageResponse()
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, response))
    }

    override fun updateVisibility(
        principal: PrincipalDetails,
        id: Long,
        request: UpdateSpotVisibilityRequest,
    ): ResponseEntity<ApiResponse<SpotAdminResponse>> {
        val adminId = requireNotNull(principal.getUser().id)
        val view = spotAdminService.updateVisibility(adminId, id, requireNotNull(request.hidden), request.memo)
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, SpotAdminResponse.from(view)))
    }

    override fun updateWinterCategories(
        principal: PrincipalDetails,
        id: Long,
        request: UpdateSpotWinterCategoriesRequest,
    ): ResponseEntity<ApiResponse<SpotAdminResponse>> {
        val adminId = requireNotNull(principal.getUser().id)
        val view = spotAdminService.updateWinterCategories(adminId, id, requireNotNull(request.categories), request.memo)
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, SpotAdminResponse.from(view)))
    }
}
