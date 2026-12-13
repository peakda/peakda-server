package com.peakda.server.domain.cardnews.presentation

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.openapi.ApiErrorResponses
import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.cardnews.entity.CardNewsType
import com.peakda.server.domain.cardnews.presentation.response.CardNewsCardResponse
import com.peakda.server.domain.cardnews.presentation.response.CardNewsDetailResponse
import com.peakda.server.domain.cardnews.presentation.response.CardNewsPeakSpotsResponse
import com.peakda.server.domain.cardnews.presentation.response.CardNewsWeeklyResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springdoc.core.annotations.ParameterObject
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam

@Tag(name = "Card News", description = "탐색 카드뉴스 API")
interface CardNewsControllerDocs {

    @Operation(
        summary = "카드뉴스 모음",
        description = "발행한 카드뉴스 가운데 노출 기간 안의 글과, 기간이 지났지만 모음에 남긴 글을 최근 발행 순으로 조회한다. " +
            "노출 시작 전인 글은 나오지 않는다. 계절 이야기 모음(SCR-022d)은 type=SEASON_STORY 로 부른다.",
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST)
    @GetMapping
    fun list(
        @Parameter(description = "유형. 생략하면 전체", example = "SEASON_STORY")
        @RequestParam(name = "type", required = false) type: CardNewsType?,
        @ParameterObject @Valid @ModelAttribute pageRequest: PageRequest,
    ): ResponseEntity<ApiResponse<PageResponse<CardNewsCardResponse>>>

    @Operation(
        summary = "카드뉴스 상세",
        description = "발행했고 노출 시작일이 지난 카드뉴스의 슬라이드, 캡션, 연결 명소, 활성 제휴 링크를 조회한다. " +
            "연결 명소는 숨긴 명소까지 칩 순서대로 주고 visible 로 구분한다. " +
            "연결 명소의 개화 상태와 찜, 알림 여부는 명소 목록과 같은 값이다. 비로그인은 찜, 알림이 false 다.",
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.CARD_NEWS_NOT_FOUND)
    @GetMapping("/{id}")
    fun detail(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails?,
        @Parameter(description = "카드뉴스 id", example = "12")
        @PathVariable("id") id: Long,
    ): ResponseEntity<ApiResponse<CardNewsDetailResponse>>

    @Operation(
        summary = "이번 주 가볼 곳의 지금 절정인 명소",
        description = "노출이 시작된 발행 가볼 곳 글을 최근 발행 순으로, 글 안에서는 칩 순서로 보며 " +
            "오늘 상태가 절정(PEAK)이나 피기 시작(STARTED)인 명소를 최대 8개 고른다. 숨긴 명소는 빼고 같은 명소는 한 번만 준다. " +
            "비로그인은 찜, 알림이 false 다.",
    )
    @GetMapping("/peak-spots")
    fun peakSpots(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails?,
    ): ResponseEntity<ApiResponse<CardNewsPeakSpotsResponse>>

    @Operation(
        summary = "이번 주 가볼 곳 주차별 목록",
        description = "노출이 시작된 발행 가볼 곳 글을 노출 종료 여부와 상관없이 선택한 연도의 주차별로 묶어 조회한다. " +
            "주는 월요일부터 일요일까지이고, 그 주 목요일이 속한 연도와 달로 n월 n주를 정한다. 글은 노출 시작일이 속한 주에 넣는다. " +
            "year 를 빼면 오늘(KST)이 속한 주의 연도다.",
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST)
    @GetMapping("/spot-recommendations/weekly")
    fun weeklyRecommendations(
        @Parameter(description = "주차 연도. 생략하면 오늘이 속한 주의 연도", example = "2026")
        @RequestParam(name = "year", required = false) @Min(2000) @Max(2100) year: Int?,
    ): ResponseEntity<ApiResponse<CardNewsWeeklyResponse>>
}
