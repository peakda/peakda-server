package com.peakda.server.domain.explore.presentation

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.openapi.ApiErrorResponses
import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.explore.application.ExploreSection
import com.peakda.server.domain.explore.presentation.response.ExploreFestivalListResponse
import com.peakda.server.domain.explore.presentation.response.ExplorePastFestivalResponse
import com.peakda.server.domain.explore.presentation.response.ExploreResponse
import com.peakda.server.domain.explore.presentation.response.ExploreResponse.ExploreSpotItem
import com.peakda.server.domain.seasonal.entity.BloomCategory
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.RequestParam

@Tag(name = "Explore", description = "탐색 큐레이션 API")
interface ExploreControllerDocs {

    @Operation(
        summary = "탐색 큐레이션 조회",
        description = "지금이 절정(최신 산출일 status=PEAK), " +
            "다음 주에 가면 좋을 곳(status=STARTED, 기본 5건), " +
            "지금 열리는 축제(진행 중이거나 14일 안에 시작하는 꽃, 트리, 일출, 빛, 눈, 얼음 축제. 날짜 미정 행사는 빼되 종료일만 정해지지 않은 트리는 맨 뒤에 넣는다), " +
            "큐레이션 카드(발행된 최신 주차순), 카드뉴스(이번 주 가볼 곳, 이번 주 계절 이야기, 알고 가면 다른 계절)를 조회한다. " +
            "개화 추정이 없으면 두 스팟 섹션은 빈 목록이다. " +
            "비로그인은 찜·알림 상태가 false이다. 명소 노출 여부는 개화 추정과 다른 도메인에서 관리하므로 " +
            "비노출 명소가 포함된 페이지는 응답 카드 수가 페이지 명소 수보다 적을 수 있다.",
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST)
    @GetMapping
    fun explore(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails?,
        @Parameter(description = "꽃 카테고리 필터", example = "CHERRY")
        @RequestParam(name = "category", required = false) category: BloomCategory?,
    ): ResponseEntity<ApiResponse<ExploreResponse>>

    @Operation(
        summary = "탐색 스팟 섹션 전체 보기",
        description = "PEAK_NOW는 최신 산출일 status=PEAK, NEXT_WEEK는 status=STARTED 명소를 페이징한다. " +
            "개화 추정이 없으면 빈 목록이다. 비노출 명소가 페이지에 포함되면 " +
            "content 건수가 totalElements 기준 건수보다 적을 수 있다.",
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST)
    @GetMapping("/spots")
    fun spots(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails?,
        @Parameter(description = "탐색 스팟 섹션", example = "PEAK_NOW")
        @RequestParam(name = "section") section: ExploreSection,
        @Parameter(description = "꽃 카테고리 필터", example = "CHERRY")
        @RequestParam(name = "category", required = false) category: BloomCategory?,
        @Valid @ModelAttribute pageRequest: PageRequest,
    ): ResponseEntity<ApiResponse<PageResponse<ExploreSpotItem>>>

    @Operation(
        summary = "탐색 축제 전체 보기",
        description = "진행 중이거나 14일 안에 시작하는 꽃, 트리, 일출, 빛, 눈, 얼음 축제를 " +
            "고정, 진행 중(종료일 순), 시작 전(시작일 순) 다음에 날짜 미정 행사(시작일 순)로 조회한다.",
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST)
    @GetMapping("/festivals")
    fun festivals(
        @Parameter(description = "꽃 카테고리 필터", example = "CHERRY")
        @RequestParam(name = "category", required = false) category: BloomCategory?,
    ): ResponseEntity<ApiResponse<ExploreFestivalListResponse>>

    @Operation(
        summary = "지난 축제 목록",
        description = "최근 1년 안에 끝난 탐색 축제를 종료일(없으면 시작일)이 속한 연도와 달로 고른다. " +
            "year, month 를 빼면 가장 최근에 축제가 끝난 연도와 달로 응답한다. 날짜 미정 행사와 기간 없이 보여 주는 일출 명소는 뺀다.",
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST)
    @GetMapping("/festivals/past")
    fun pastFestivals(
        @Parameter(description = "연도", example = "2026")
        @RequestParam(name = "year", required = false) @Min(2000) @Max(2100) year: Int?,
        @Parameter(description = "달(1~12)", example = "11")
        @RequestParam(name = "month", required = false) @Min(1) @Max(12) month: Int?,
        @Valid @ModelAttribute pageRequest: PageRequest,
    ): ResponseEntity<ApiResponse<ExplorePastFestivalResponse>>
}
