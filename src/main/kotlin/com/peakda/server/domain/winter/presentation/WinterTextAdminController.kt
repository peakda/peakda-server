package com.peakda.server.domain.winter.presentation

import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.winter.application.WinterTextService
import com.peakda.server.domain.winter.entity.WinterPushMessageKey
import com.peakda.server.domain.winter.presentation.request.SaveWinterConsentTextRequest
import com.peakda.server.domain.winter.presentation.request.SaveWinterPushMessageRequest
import com.peakda.server.domain.winter.presentation.response.WinterConsentTextResponse
import com.peakda.server.domain.winter.presentation.response.WinterPushMessageResponse
import com.peakda.server.domain.winter.presentation.response.WinterTextsResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/winter-texts")
class WinterTextAdminController(
    private val textService: WinterTextService,
) : WinterTextAdminControllerDocs {

    override fun get(): ResponseEntity<ApiResponse<WinterTextsResponse>> = ok(
        WinterTextsResponse(
            pushMessages = textService.pushMessages().map(WinterPushMessageResponse::from),
            consent = WinterConsentTextResponse.from(textService.currentConsent()),
        ),
    )

    override fun savePushMessage(
        principal: PrincipalDetails,
        key: WinterPushMessageKey,
        request: SaveWinterPushMessageRequest,
    ): ResponseEntity<ApiResponse<WinterPushMessageResponse>> {
        val message = textService.changePushMessage(
            principal.adminId(),
            key,
            requireNotNull(request.title),
            requireNotNull(request.body),
        )
        return ok(WinterPushMessageResponse.from(message))
    }

    override fun saveConsent(
        principal: PrincipalDetails,
        request: SaveWinterConsentTextRequest,
    ): ResponseEntity<ApiResponse<WinterConsentTextResponse>> {
        val consent = textService.saveConsent(principal.adminId(), requireNotNull(request.title), requireNotNull(request.body))
        return ok(WinterConsentTextResponse.from(consent))
    }

    private fun PrincipalDetails.adminId(): Long = requireNotNull(getUser().id)

    private fun <T> ok(data: T): ResponseEntity<ApiResponse<T>> = ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, data))
}
