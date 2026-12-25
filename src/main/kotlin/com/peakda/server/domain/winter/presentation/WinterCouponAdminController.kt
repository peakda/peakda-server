package com.peakda.server.domain.winter.presentation

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.common.page.toPageResponse
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.winter.application.WinterCouponAdminService
import com.peakda.server.domain.winter.application.WinterCouponEntryFilter
import com.peakda.server.domain.winter.presentation.request.DrawWinterCouponRequest
import com.peakda.server.domain.winter.presentation.request.MarkWinterCouponSentRequest
import com.peakda.server.domain.winter.presentation.request.ReviewWinterCouponEntryRequest
import com.peakda.server.domain.winter.presentation.response.WinterCouponCaptureResponse
import com.peakda.server.domain.winter.presentation.response.WinterCouponEntryAdminResponse
import com.peakda.server.domain.winter.presentation.response.WinterCouponOverviewResponse
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/winter-coupon")
class WinterCouponAdminController(
    private val couponAdminService: WinterCouponAdminService,
) : WinterCouponAdminControllerDocs {

    override fun overview(): ResponseEntity<ApiResponse<WinterCouponOverviewResponse>> =
        ok(WinterCouponOverviewResponse.from(couponAdminService.overview()))

    override fun list(
        filter: WinterCouponEntryFilter,
        pageRequest: PageRequest,
    ): ResponseEntity<ApiResponse<PageResponse<WinterCouponEntryAdminResponse>>> {
        val page = couponAdminService.list(filter, pageRequest.toPageable(Sort.by(Sort.Direction.ASC, "id")))
        return ok(page.map(WinterCouponEntryAdminResponse::from).toPageResponse())
    }

    override fun capture(id: Long): ResponseEntity<ApiResponse<WinterCouponCaptureResponse>> =
        ok(WinterCouponCaptureResponse(couponAdminService.captureUrl(id)))

    override fun review(
        principal: PrincipalDetails,
        id: Long,
        request: ReviewWinterCouponEntryRequest,
    ): ResponseEntity<ApiResponse<WinterCouponEntryAdminResponse>> {
        val view = couponAdminService.review(
            principal.adminId(),
            id,
            requireNotNull(request.status),
            requireNotNull(request.submittedAt),
        )
        return ok(WinterCouponEntryAdminResponse.from(view))
    }

    override fun draw(
        principal: PrincipalDetails,
        request: DrawWinterCouponRequest,
    ): ResponseEntity<ApiResponse<WinterCouponOverviewResponse>> =
        ok(WinterCouponOverviewResponse.from(couponAdminService.draw(principal.adminId(), requireNotNull(request.winnerCount))))

    override fun announce(principal: PrincipalDetails): ResponseEntity<ApiResponse<WinterCouponOverviewResponse>> =
        ok(WinterCouponOverviewResponse.from(couponAdminService.announce(principal.adminId())))

    override fun markSent(
        principal: PrincipalDetails,
        id: Long,
        request: MarkWinterCouponSentRequest,
    ): ResponseEntity<ApiResponse<WinterCouponEntryAdminResponse>> {
        val view = couponAdminService.markCouponSent(principal.adminId(), id, requireNotNull(request.sent))
        return ok(WinterCouponEntryAdminResponse.from(view))
    }

    private fun PrincipalDetails.adminId(): Long = requireNotNull(getUser().id)

    private fun <T> ok(data: T): ResponseEntity<ApiResponse<T>> = ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, data))
}
