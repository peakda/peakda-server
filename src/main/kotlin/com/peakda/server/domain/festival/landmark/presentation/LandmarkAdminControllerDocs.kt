package com.peakda.server.domain.festival.landmark.presentation

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.openapi.ApiErrorResponses
import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.application.LandmarkAdminFilter
import com.peakda.server.domain.festival.landmark.presentation.request.SaveLandmarkRequest
import com.peakda.server.domain.festival.landmark.presentation.response.LandmarkAdminCountsResponse
import com.peakda.server.domain.festival.landmark.presentation.response.LandmarkAdminDetailResponse
import com.peakda.server.domain.festival.landmark.presentation.response.LandmarkAdminSummaryResponse
import com.peakda.server.domain.festival.landmark.presentation.response.LandmarkDuplicateResponse
import com.peakda.server.domain.festival.landmark.presentation.response.LandmarkTourApiPrefillResponse
import com.peakda.server.domain.festival.presentation.response.FestivalIdResponse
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

@Tag(name = "Landmark Admin", description = "트리·일출 명소 관리자 API")
interface LandmarkAdminControllerDocs {

    @Operation(
        summary = "트리·일출 명소 목록",
        description = "축제 id 내림차순이다. filter=RECHECK 는 확인일이 30일을 넘었거나 없는 명소와 종료일이 추정·미정인 명소" +
            "(확정 종료일이 지난 명소 제외), ENDING_SOON 은 확정 종료일이 오늘부터 14일 안인 명소다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN, ErrorCode.LANDMARK_INVALID)
    @GetMapping
    fun list(
        @Parameter(description = "이름 부분 검색어", example = "성산")
        @RequestParam(name = "q", required = false) query: String?,
        @Parameter(description = "종류. TREE·SUNRISE. 없으면 둘 다", example = "TREE")
        @RequestParam(name = "kind", required = false) kind: FestivalKind?,
        @Parameter(description = "공개 상태. DRAFT·PUBLISHED. 없으면 전체", example = "PUBLISHED")
        @RequestParam(name = "status", required = false) status: FestivalEditorialStatus?,
        @Parameter(description = "빠른 필터. RECHECK·ENDING_SOON", example = "RECHECK")
        @RequestParam(name = "filter", required = false) filter: LandmarkAdminFilter?,
        @ParameterObject @Valid @ModelAttribute pageRequest: PageRequest,
    ): ResponseEntity<ApiResponse<PageResponse<LandmarkAdminSummaryResponse>>>

    @Operation(
        summary = "트리·일출 명소 빠른 필터 건수",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN)
    @GetMapping("/counts")
    fun counts(): ResponseEntity<ApiResponse<LandmarkAdminCountsResponse>>

    @Operation(
        summary = "이름이 겹치는 가까운 명소",
        description = "좌표 200m 안에서 공백·대소문자를 무시한 이름이 같거나 한쪽이 다른 쪽을 포함하는 트리·일출 명소를 가까운 순으로 준다. " +
            "저장 전 중복 경고에 쓴다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN)
    @GetMapping("/duplicates")
    fun duplicates(
        @Parameter(description = "명소 이름", example = "성산일출봉", required = true)
        @RequestParam("name") name: String,
        @Parameter(description = "위도", example = "33.4581", required = true)
        @RequestParam("latitude") latitude: Double,
        @Parameter(description = "경도", example = "126.9425", required = true)
        @RequestParam("longitude") longitude: Double,
        @Parameter(description = "수정 중인 명소 id. 결과에서 뺀다", example = "20886")
        @RequestParam(name = "excludeFestivalId", required = false) excludeFestivalId: Long?,
    ): ResponseEntity<ApiResponse<List<LandmarkDuplicateResponse>>>

    @Operation(
        summary = "TourAPI 정보 불러오기",
        description = "수집해 둔 관광지 정보에서 이름·주소·좌표·운영 시간·쉬는 날·요금·주차 원문을 준다. 외부 API 를 부르지 않는다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN, ErrorCode.LANDMARK_TOUR_API_NOT_FOUND)
    @GetMapping("/tour-api/{contentId}")
    fun tourApiPrefill(
        @Parameter(description = "TourAPI contentid", example = "126439")
        @PathVariable("contentId") contentId: String,
    ): ResponseEntity<ApiResponse<LandmarkTourApiPrefillResponse>>

    @Operation(
        summary = "트리·일출 명소 등록 폼 조회",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN, ErrorCode.LANDMARK_NOT_FOUND)
    @GetMapping("/{festivalId}")
    fun detail(
        @Parameter(description = "명소(축제) id", example = "20886")
        @PathVariable("festivalId") festivalId: Long,
    ): ResponseEntity<ApiResponse<LandmarkAdminDetailResponse>>

    @Operation(
        summary = "트리·일출 명소 임시 저장(새로 등록)",
        description = "임시 저장 상태로 만든다. 트리는 전시 시작일이 필요하다. 공개는 별도 API 로 한다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(
        ErrorCode.INVALID_REQUEST,
        ErrorCode.UNAUTHORIZED,
        ErrorCode.FORBIDDEN,
        ErrorCode.LANDMARK_INVALID,
        ErrorCode.FESTIVAL_DUPLICATED,
    )
    @PostMapping
    fun create(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Valid @RequestBody request: SaveLandmarkRequest,
    ): ResponseEntity<ApiResponse<FestivalIdResponse>>

    @Operation(
        summary = "트리·일출 명소 저장",
        description = "공개 상태는 그대로 둔다. 공개 조건을 채운 공개 명소는 조건을 비우는 저장을 거절한다. 하위 목록은 요청 배열로 전부 교체한다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(
        ErrorCode.INVALID_REQUEST,
        ErrorCode.UNAUTHORIZED,
        ErrorCode.FORBIDDEN,
        ErrorCode.LANDMARK_NOT_FOUND,
        ErrorCode.LANDMARK_INVALID,
        ErrorCode.LANDMARK_NOT_PUBLISHABLE,
        ErrorCode.FESTIVAL_DUPLICATED,
        ErrorCode.FESTIVAL_NOT_EDITABLE,
    )
    @PutMapping("/{festivalId}")
    fun update(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "명소(축제) id", example = "20886")
        @PathVariable("festivalId") festivalId: Long,
        @Valid @RequestBody request: SaveLandmarkRequest,
    ): ResponseEntity<ApiResponse<Unit>>

    @Operation(
        summary = "트리·일출 명소 공개",
        description = "지역 표시·좌표·출처 1개 이상, 트리는 장소 유형(매장이면 유형 뱃지)·종료일 상태(확정이면 종료일)·점등 상태" +
            "(확인이면 점등·소등 시각)가 있어야 한다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(
        ErrorCode.INVALID_REQUEST,
        ErrorCode.UNAUTHORIZED,
        ErrorCode.FORBIDDEN,
        ErrorCode.LANDMARK_NOT_FOUND,
        ErrorCode.LANDMARK_NOT_PUBLISHABLE,
    )
    @PutMapping("/{festivalId}/publish")
    fun publish(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "명소(축제) id", example = "20886")
        @PathVariable("festivalId") festivalId: Long,
    ): ResponseEntity<ApiResponse<Unit>>

    @Operation(
        summary = "트리·일출 명소 공개 중단",
        description = "임시 저장 상태로 되돌린다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN, ErrorCode.LANDMARK_NOT_FOUND)
    @DeleteMapping("/{festivalId}/publish")
    fun unpublish(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "명소(축제) id", example = "20886")
        @PathVariable("festivalId") festivalId: Long,
    ): ResponseEntity<ApiResponse<Unit>>
}
