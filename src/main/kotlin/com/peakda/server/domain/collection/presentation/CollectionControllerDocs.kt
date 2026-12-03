package com.peakda.server.domain.collection.presentation

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.openapi.ApiErrorResponses
import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.collection.presentation.response.CollectionFlowerRecordsResponse
import com.peakda.server.domain.collection.presentation.response.CollectionSummaryResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam

@Tag(name = "Collection", description = "계절 도감 API")
interface CollectionControllerDocs {

    @Operation(
        summary = "계절 도감 조회",
        description = "사용자의 한 해 계절 도감(SCR-024 My 카드·024h 타인 프로필·024j·k)을 조회한다. " +
            "그 해 방문일로 게시한 기록에 그 꽃으로 연결된 식물이 1개 이상 태깅되면 수집이다. " +
            "year를 생략하면 올해(한국 시간)이며 2000년~올해만 허용한다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED, ErrorCode.RESOURCE_NOT_FOUND)
    @GetMapping("/{userId}/collection")
    fun summary(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "도감 주인 사용자 id", example = "42")
        @PathVariable("userId") userId: Long,
        @Parameter(description = "연도. 없으면 올해", example = "2026")
        @RequestParam("year", required = false) year: Int?,
    ): ResponseEntity<ApiResponse<CollectionSummaryResponse>>

    @Operation(
        summary = "꽃별 기록 조회",
        description = "사용자가 한 해 동안 그 꽃 태그로 남긴 게시 기록을 방문일 최신순으로 조회한다(SCR-024l). " +
            "헤더용 기록 수·첫 기록과 연도 칩, 기록 없음 화면(SCR-024m)의 평년 절정 시기를 함께 준다. " +
            "year를 생략하면 올해(한국 시간)이며 2000년~올해만 허용한다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED, ErrorCode.RESOURCE_NOT_FOUND)
    @GetMapping("/{userId}/collection/{flower}")
    fun flowerRecords(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "도감 주인 사용자 id", example = "42")
        @PathVariable("userId") userId: Long,
        @Parameter(description = "도감 꽃 키", example = "CHERRY")
        @PathVariable("flower") flower: CollectionFlower,
        @Parameter(description = "연도. 없으면 올해", example = "2026")
        @RequestParam("year", required = false) year: Int?,
        @Valid @ModelAttribute pageRequest: PageRequest,
    ): ResponseEntity<ApiResponse<CollectionFlowerRecordsResponse>>
}
