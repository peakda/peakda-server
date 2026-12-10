package com.peakda.server.domain.cardnews.presentation

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.openapi.ApiErrorResponses
import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.cardnews.entity.CardNewsStatus
import com.peakda.server.domain.cardnews.entity.CardNewsType
import com.peakda.server.domain.cardnews.presentation.request.SaveCardNewsRequest
import com.peakda.server.domain.cardnews.presentation.response.CardNewsAdminDetailResponse
import com.peakda.server.domain.cardnews.presentation.response.CardNewsAdminSummaryResponse
import com.peakda.server.domain.cardnews.presentation.response.CardNewsIdResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springdoc.core.annotations.ParameterObject
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam

@Tag(name = "Card News Admin", description = "카드뉴스 관리자 API")
interface CardNewsAdminControllerDocs {

    @Operation(
        summary = "카드뉴스 관리자 목록",
        description = "상태와 유형으로 거르고 최근 등록 순으로 조회한다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN)
    @GetMapping
    fun list(
        @Parameter(description = "상태. 생략하면 전체", example = "DRAFT")
        @RequestParam(name = "status", required = false) status: CardNewsStatus?,
        @Parameter(description = "유형. 생략하면 전체", example = "SEASON_STORY")
        @RequestParam(name = "type", required = false) type: CardNewsType?,
        @ParameterObject @Valid @ModelAttribute pageRequest: PageRequest,
    ): ResponseEntity<ApiResponse<PageResponse<CardNewsAdminSummaryResponse>>>

    @Operation(
        summary = "카드뉴스 관리자 상세",
        description = "상태와 관계없이 조회한다. 숨긴 명소와 비활성 제휴 링크도 포함한다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN, ErrorCode.CARD_NEWS_NOT_FOUND)
    @GetMapping("/{id}")
    fun detail(
        @Parameter(description = "카드뉴스 id", example = "12")
        @PathVariable("id") id: Long,
    ): ResponseEntity<ApiResponse<CardNewsAdminDetailResponse>>

    @Operation(
        summary = "카드뉴스 등록",
        description = "PUBLISHED 로 저장하면 발행 시각을 기록한다. 명소 추천을 발행하려면 연결 명소가 1개 이상 있어야 한다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(
        ErrorCode.INVALID_REQUEST,
        ErrorCode.UNAUTHORIZED,
        ErrorCode.FORBIDDEN,
        ErrorCode.CARD_NEWS_INVALID_PERIOD,
        ErrorCode.CARD_NEWS_SPOT_REQUIRED,
        ErrorCode.CARD_NEWS_SPOT_INVALID,
        ErrorCode.PARTNER_LINK_NOT_FOUND,
    )
    @PostMapping
    fun create(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Valid @RequestBody request: SaveCardNewsRequest,
    ): ResponseEntity<ApiResponse<CardNewsIdResponse>>

    @Operation(
        summary = "카드뉴스 수정",
        description = "슬라이드와 연결 명소는 요청 배열 전체로 교체한다. 제휴 링크는 linkId 를 보낸 링크를 고치고, " +
            "새 링크를 추가하고, 빠진 링크를 지운다. 이미 발행한 글은 발행 시각을 유지하고, DRAFT 로 바꾸면 지운다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(
        ErrorCode.INVALID_REQUEST,
        ErrorCode.UNAUTHORIZED,
        ErrorCode.FORBIDDEN,
        ErrorCode.CARD_NEWS_NOT_FOUND,
        ErrorCode.CARD_NEWS_INVALID_PERIOD,
        ErrorCode.CARD_NEWS_SPOT_REQUIRED,
        ErrorCode.CARD_NEWS_SPOT_INVALID,
        ErrorCode.PARTNER_LINK_NOT_FOUND,
    )
    @PutMapping("/{id}")
    fun update(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "카드뉴스 id", example = "12")
        @PathVariable("id") id: Long,
        @Valid @RequestBody request: SaveCardNewsRequest,
    ): ResponseEntity<ApiResponse<Unit>>

    @Operation(
        summary = "카드뉴스 삭제",
        description = "슬라이드, 연결 명소, 제휴 링크를 함께 지운다. 제휴 링크 클릭 기록은 남긴다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN, ErrorCode.CARD_NEWS_NOT_FOUND)
    @DeleteMapping("/{id}")
    fun delete(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "카드뉴스 id", example = "12")
        @PathVariable("id") id: Long,
    ): ResponseEntity<ApiResponse<Unit>>
}
