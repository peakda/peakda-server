package com.peakda.server.domain.notification.presentation

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.openapi.ApiErrorResponses
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.notification.presentation.response.FlowerAlertSubscriptionsResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping

@Tag(name = "Flower Alert", description = "꽃 소식 알림 구독 API")
interface FlowerAlertSubscriptionControllerDocs {

    @Operation(
        summary = "꽃 소식 알림 구독 목록",
        description = "현재 사용자가 구독한 꽃을 도감 순서로 조회한다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.UNAUTHORIZED)
    @GetMapping
    fun list(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
    ): ResponseEntity<ApiResponse<FlowerAlertSubscriptionsResponse>>

    @Operation(
        summary = "꽃 소식 알림 구독",
        description = "피드 작년 기록 배너의 '소식 받기'(SCR-023e)와 도감 '피기 시작하면 알림 받기'(SCR-024m)에 쓴다. " +
            "이미 구독 중이어도 성공한다. 발송 조건은 후속 작업에서 정한다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED)
    @PutMapping("/{flower}")
    fun subscribe(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "도감 꽃 키", example = "SUNFLOWER")
        @PathVariable("flower") flower: CollectionFlower,
    ): ResponseEntity<ApiResponse<Unit>>

    @Operation(
        summary = "꽃 소식 알림 구독 해제",
        description = "구독하지 않은 꽃이어도 성공한다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED)
    @DeleteMapping("/{flower}")
    fun unsubscribe(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "도감 꽃 키", example = "SUNFLOWER")
        @PathVariable("flower") flower: CollectionFlower,
    ): ResponseEntity<ApiResponse<Unit>>
}
