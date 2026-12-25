package com.peakda.server.domain.winter.presentation

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.openapi.ApiErrorResponses
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.winter.entity.WinterPushMessageKey
import com.peakda.server.domain.winter.presentation.request.SaveWinterConsentTextRequest
import com.peakda.server.domain.winter.presentation.request.SaveWinterPushMessageRequest
import com.peakda.server.domain.winter.presentation.response.WinterConsentTextResponse
import com.peakda.server.domain.winter.presentation.response.WinterPushMessageResponse
import com.peakda.server.domain.winter.presentation.response.WinterTextsResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody

@Tag(name = "Admin Winter Text", description = "백오피스 겨울 이벤트 문구 API")
interface WinterTextAdminControllerDocs {

    @Operation(
        summary = "겨울 이벤트 문구 조회",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN)
    @GetMapping
    fun get(): ResponseEntity<ApiResponse<WinterTextsResponse>>

    @Operation(
        summary = "푸시 문구 수정",
        description = "저장한 뒤 보내는 알림부터 적용한다. 본문에는 응답의 placeholder 만 중괄호로 쓸 수 있다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN, ErrorCode.WINTER_TEXT_INVALID)
    @PutMapping("/push-messages/{key}")
    fun savePushMessage(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "보내는 상황", example = "FIRST_LINE") @PathVariable("key") key: WinterPushMessageKey,
        @Valid @RequestBody request: SaveWinterPushMessageRequest,
    ): ResponseEntity<ApiResponse<WinterPushMessageResponse>>

    @Operation(
        summary = "개인정보 동의 문구 저장",
        description = "새 버전으로 쌓는다. 이미 응모한 사람이 동의한 이전 문구는 그대로 남는다. 내용이 같으면 새 버전을 만들지 않는다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN, ErrorCode.WINTER_TEXT_INVALID)
    @PostMapping("/consent")
    fun saveConsent(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Valid @RequestBody request: SaveWinterConsentTextRequest,
    ): ResponseEntity<ApiResponse<WinterConsentTextResponse>>
}
