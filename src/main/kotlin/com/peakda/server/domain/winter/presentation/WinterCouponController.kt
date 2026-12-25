package com.peakda.server.domain.winter.presentation

import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.winter.application.SubmitWinterCouponCommand
import com.peakda.server.domain.winter.application.WinterCouponService
import com.peakda.server.domain.winter.application.WinterSummaryService
import com.peakda.server.domain.winter.application.WinterTextService
import com.peakda.server.domain.winter.presentation.request.ChangeWinterCouponPhoneRequest
import com.peakda.server.domain.winter.presentation.request.ChangeWinterNextEventConsentRequest
import com.peakda.server.domain.winter.presentation.response.WinterConsentTextResponse
import com.peakda.server.domain.winter.presentation.response.WinterCouponEntryResponse
import com.peakda.server.domain.winter.presentation.response.WinterNextEventConsentResponse
import com.peakda.server.domain.winter.presentation.response.WinterSummaryResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile

@RestController
@RequestMapping("/api/winter")
class WinterCouponController(
    private val couponService: WinterCouponService,
    private val summaryService: WinterSummaryService,
    private val textService: WinterTextService,
) : WinterCouponControllerDocs {

    override fun getSummary(principal: PrincipalDetails): ResponseEntity<ApiResponse<WinterSummaryResponse>> =
        ok(WinterSummaryResponse.from(summaryService.get(principal.userId())))

    override fun getConsentText(): ResponseEntity<ApiResponse<WinterConsentTextResponse>> =
        ok(WinterConsentTextResponse.from(textService.currentConsent()))

    override fun getEntry(principal: PrincipalDetails): ResponseEntity<ApiResponse<WinterCouponEntryResponse?>> =
        ok(couponService.get(principal.userId())?.let(WinterCouponEntryResponse::from))

    override fun submitEntry(
        principal: PrincipalDetails,
        instagramId: String,
        phone: String?,
        consentVersion: String,
        capture: MultipartFile?,
    ): ResponseEntity<ApiResponse<WinterCouponEntryResponse>> {
        val view = couponService.submit(
            SubmitWinterCouponCommand(principal.userId(), instagramId, phone, consentVersion, capture),
        )
        return ok(WinterCouponEntryResponse.from(view))
    }

    override fun changePhone(
        principal: PrincipalDetails,
        request: ChangeWinterCouponPhoneRequest,
    ): ResponseEntity<ApiResponse<WinterCouponEntryResponse>> =
        ok(WinterCouponEntryResponse.from(couponService.changePhone(principal.userId(), requireNotNull(request.phone))))

    override fun changeNextEventConsent(
        principal: PrincipalDetails,
        request: ChangeWinterNextEventConsentRequest,
    ): ResponseEntity<ApiResponse<WinterNextEventConsentResponse>> {
        val agreed = couponService.changeNextEventConsent(
            principal.userId(),
            requireNotNull(request.agreed),
            requireNotNull(request.consentVersion),
        )
        return ok(WinterNextEventConsentResponse(agreed))
    }

    private fun PrincipalDetails.userId(): Long = requireNotNull(getUser().id)

    private fun <T> ok(data: T): ResponseEntity<ApiResponse<T>> = ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, data))
}
