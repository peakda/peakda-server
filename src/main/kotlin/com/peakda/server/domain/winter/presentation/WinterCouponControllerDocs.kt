package com.peakda.server.domain.winter.presentation

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.openapi.ApiErrorResponses
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.winter.presentation.request.ChangeWinterCouponPhoneRequest
import com.peakda.server.domain.winter.presentation.request.ChangeWinterNextEventConsentRequest
import com.peakda.server.domain.winter.presentation.response.WinterConsentTextResponse
import com.peakda.server.domain.winter.presentation.response.WinterCouponEntryResponse
import com.peakda.server.domain.winter.presentation.response.WinterNextEventConsentResponse
import com.peakda.server.domain.winter.presentation.response.WinterSummaryResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RequestPart
import org.springframework.web.multipart.MultipartFile

@Tag(name = "Winter Coupon", description = "겨울 빙고 커피 쿠폰 응모와 이벤트 요약 API")
interface WinterCouponControllerDocs {

    @Operation(
        summary = "내 겨울 이벤트 요약 조회",
        description = "유형, 빙고판, 응모 상태를 한 번에 준다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.UNAUTHORIZED)
    @GetMapping("/summary")
    fun getSummary(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
    ): ResponseEntity<ApiResponse<WinterSummaryResponse>>

    @Operation(
        summary = "개인정보 동의 문구 조회",
        description = "응모 화면에 보여 줄 문구와 버전을 준다. 응모할 때 본 문구의 버전을 consentVersion 으로 보낸다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.UNAUTHORIZED)
    @GetMapping("/coupon-consent")
    fun getConsentText(): ResponseEntity<ApiResponse<WinterConsentTextResponse>>

    @Operation(
        summary = "내 쿠폰 응모 조회",
        description = "응모하지 않았으면 data 가 null 이다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.UNAUTHORIZED)
    @GetMapping("/coupon-entry")
    fun getEntry(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
    ): ResponseEntity<ApiResponse<WinterCouponEntryResponse?>>

    @Operation(
        summary = "쿠폰 응모·수정",
        description = "9칸을 모두 채운 사람만 계정당 한 번 응모하고 마감까지 고칠 수 있다. 고칠 때 phone 이나 capture 를 빼면 기존 값을 유지한다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(
        ErrorCode.INVALID_REQUEST,
        ErrorCode.UNAUTHORIZED,
        ErrorCode.WINTER_COUPON_ENTRY_INVALID,
        ErrorCode.INVALID_IMAGE_FORMAT,
        ErrorCode.IMAGE_SIZE_EXCEEDED,
        ErrorCode.WINTER_COUPON_BINGO_INCOMPLETE,
        ErrorCode.WINTER_EVENT_ENDED,
        ErrorCode.WINTER_COUPON_UNAVAILABLE,
    )
    @PutMapping("/coupon-entry", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun submitEntry(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "인스타그램 아이디. 영문·숫자·마침표·밑줄 30자까지", example = "peakda.friend")
        @RequestParam("instagramId") instagramId: String,
        @Parameter(description = "010으로 시작하는 11자리. 처음 응모할 때 필수", example = "010-1234-5678")
        @RequestParam("phone", required = false) phone: String?,
        @Parameter(description = "동의한 개인정보 수집 문구의 버전", example = "v1")
        @RequestParam("consentVersion") consentVersion: String,
        @Parameter(description = "스토리 캡처 이미지 1장(jpeg/png/webp, 10MB 이하). 처음 응모할 때 필수")
        @RequestPart("capture", required = false) capture: MultipartFile?,
    ): ResponseEntity<ApiResponse<WinterCouponEntryResponse>>

    @Operation(
        summary = "쿠폰 받을 번호 변경",
        description = "마감 전에는 응모자 누구나, 발표 뒤에는 당첨자가 쿠폰을 받기 전까지 바꿀 수 있다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(
        ErrorCode.UNAUTHORIZED,
        ErrorCode.WINTER_COUPON_ENTRY_INVALID,
        ErrorCode.WINTER_COUPON_ENTRY_NOT_FOUND,
        ErrorCode.WINTER_COUPON_NOT_EDITABLE,
    )
    @PatchMapping("/coupon-entry/phone")
    fun changePhone(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Valid @RequestBody request: ChangeWinterCouponPhoneRequest,
    ): ResponseEntity<ApiResponse<WinterCouponEntryResponse>>

    @Operation(
        summary = "다음 이벤트 소식 받기 동의 변경",
        description = "동의 여부와 문구 버전, 시각을 저장한다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED)
    @PutMapping("/next-event-alert")
    fun changeNextEventConsent(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Valid @RequestBody request: ChangeWinterNextEventConsentRequest,
    ): ResponseEntity<ApiResponse<WinterNextEventConsentResponse>>
}
