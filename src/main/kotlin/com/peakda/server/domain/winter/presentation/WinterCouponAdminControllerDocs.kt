package com.peakda.server.domain.winter.presentation

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.openapi.ApiErrorResponses
import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.winter.application.WinterCouponEntryFilter
import com.peakda.server.domain.winter.presentation.request.DrawWinterCouponRequest
import com.peakda.server.domain.winter.presentation.request.MarkWinterCouponSentRequest
import com.peakda.server.domain.winter.presentation.request.ReviewWinterCouponEntryRequest
import com.peakda.server.domain.winter.presentation.response.WinterCouponCaptureResponse
import com.peakda.server.domain.winter.presentation.response.WinterCouponEntryAdminResponse
import com.peakda.server.domain.winter.presentation.response.WinterCouponOverviewResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springdoc.core.annotations.ParameterObject
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam

@Tag(name = "Admin Winter Coupon", description = "백오피스 겨울 쿠폰 응모 확인·추첨 API")
interface WinterCouponAdminControllerDocs {

    @Operation(
        summary = "응모 현황 조회",
        description = "상태별 응모 수와 발표 여부를 준다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN)
    @GetMapping
    fun overview(): ResponseEntity<ApiResponse<WinterCouponOverviewResponse>>

    @Operation(
        summary = "응모 목록 조회",
        description = "먼저 응모한 순서로 페이징한다. 번호는 당첨자만 전부 보인다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN)
    @GetMapping("/entries")
    fun list(
        @Parameter(description = "보여 줄 응모", example = "CHECKING")
        @RequestParam(name = "filter", defaultValue = "ALL") filter: WinterCouponEntryFilter,
        @ParameterObject @Valid @ModelAttribute pageRequest: PageRequest,
    ): ResponseEntity<ApiResponse<PageResponse<WinterCouponEntryAdminResponse>>>

    @Operation(
        summary = "스토리 캡처 주소 발급",
        description = "비공개로 보관한 캡처를 볼 수 있는, 곧 만료되는 주소를 준다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(
        ErrorCode.UNAUTHORIZED,
        ErrorCode.FORBIDDEN,
        ErrorCode.WINTER_COUPON_ENTRY_NOT_FOUND,
        ErrorCode.WINTER_COUPON_UNAVAILABLE,
    )
    @GetMapping("/entries/{id}/capture")
    fun capture(
        @Parameter(description = "응모 id", example = "12") @PathVariable("id") id: Long,
    ): ResponseEntity<ApiResponse<WinterCouponCaptureResponse>>

    @Operation(
        summary = "응모 확인",
        description = "확인 완료, 제외, 확인 전으로 바꾼다. 뽑힌 사람을 제외하면 당첨도 풀린다. 발표 뒤에는 바꿀 수 없다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(
        ErrorCode.INVALID_REQUEST,
        ErrorCode.UNAUTHORIZED,
        ErrorCode.FORBIDDEN,
        ErrorCode.WINTER_COUPON_ENTRY_NOT_FOUND,
        ErrorCode.WINTER_COUPON_ENTRY_CHANGED,
        ErrorCode.WINTER_COUPON_ALREADY_ANNOUNCED,
    )
    @PatchMapping("/entries/{id}/review")
    fun review(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "응모 id", example = "12") @PathVariable("id") id: Long,
        @Valid @RequestBody request: ReviewWinterCouponEntryRequest,
    ): ResponseEntity<ApiResponse<WinterCouponEntryAdminResponse>>

    @Operation(
        summary = "당첨자 추첨",
        description = "마감 뒤 확인 전 응모가 없을 때, 확인 완료한 응모에서 무작위로 뽑는다. 이미 뽑은 사람은 두고 모자란 만큼만 채운다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(
        ErrorCode.INVALID_REQUEST,
        ErrorCode.UNAUTHORIZED,
        ErrorCode.FORBIDDEN,
        ErrorCode.WINTER_COUPON_DRAW_NOT_READY,
        ErrorCode.WINTER_COUPON_ALREADY_ANNOUNCED,
    )
    @PostMapping("/draw")
    fun draw(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Valid @RequestBody request: DrawWinterCouponRequest,
    ): ResponseEntity<ApiResponse<WinterCouponOverviewResponse>>

    @Operation(
        summary = "당첨 발표",
        description = "응모자에게 결과를 공개하고 알림을 보낸다. 되돌릴 수 없다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(
        ErrorCode.UNAUTHORIZED,
        ErrorCode.FORBIDDEN,
        ErrorCode.WINTER_COUPON_DRAW_NOT_READY,
        ErrorCode.WINTER_COUPON_ALREADY_ANNOUNCED,
    )
    @PostMapping("/announce")
    fun announce(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
    ): ResponseEntity<ApiResponse<WinterCouponOverviewResponse>>

    @Operation(
        summary = "쿠폰 발송 표시",
        description = "당첨자에게 쿠폰을 보냈다고 표시한다. 표시하면 당첨자가 번호를 바꿀 수 없다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(
        ErrorCode.INVALID_REQUEST,
        ErrorCode.UNAUTHORIZED,
        ErrorCode.FORBIDDEN,
        ErrorCode.WINTER_COUPON_ENTRY_NOT_FOUND,
        ErrorCode.WINTER_COUPON_NOT_WINNER,
    )
    @PatchMapping("/entries/{id}/sent")
    fun markSent(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "응모 id", example = "12") @PathVariable("id") id: Long,
        @Valid @RequestBody request: MarkWinterCouponSentRequest,
    ): ResponseEntity<ApiResponse<WinterCouponEntryAdminResponse>>
}
