package com.peakda.server.domain.spot.presentation

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.openapi.ApiErrorResponses
import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.entity.WinterCategory
import com.peakda.server.domain.spot.presentation.request.UpdateSpotVisibilityRequest
import com.peakda.server.domain.spot.presentation.request.UpdateSpotWinterCategoriesRequest
import com.peakda.server.domain.spot.presentation.response.SpotAdminResponse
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
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam

@Tag(name = "Spot Admin", description = "관리자 명소 노출 관리 API")
interface SpotAdminControllerDocs {

    @Operation(
        summary = "명소 노출 관리 목록",
        description = "공개 여부와 관계없이 스팟을 이름 부분일치로 최신 등록순 조회한다. " +
            "명소형 스팟은 관광공사 분류 코드와 제외 분류 해당 여부를 함께 준다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN)
    @GetMapping
    fun list(
        @Parameter(description = "스팟 이름 검색어. 없으면 전체", example = "본점")
        @RequestParam(name = "q", required = false) q: String?,
        @Parameter(description = "스팟 종류", example = "ATTRACTION")
        @RequestParam(name = "type", required = false) type: SpotType?,
        @Parameter(description = "true면 관리자가 숨긴 스팟만, false면 숨기지 않은 스팟만. 없으면 전체", example = "true")
        @RequestParam(name = "hiddenByAdmin", required = false) hiddenByAdmin: Boolean?,
        @Parameter(description = "겨울 명소 구분. 없으면 전체", example = "TREE")
        @RequestParam(name = "winterCategory", required = false) winterCategory: WinterCategory?,
        @ParameterObject @Valid @ModelAttribute pageRequest: PageRequest,
    ): ResponseEntity<ApiResponse<PageResponse<SpotAdminResponse>>>

    @Operation(
        summary = "명소 숨김·해제",
        description = "스팟을 검색·탐색·찜 목록 등 서비스 노출에서 숨기거나 숨김을 해제한다. " +
            "숨긴 명소형 스팟은 관광정보 동기화가 다시 공개하지 않는다. " +
            "해제하면 사용자 장소는 바로 공개하고, 명소형 스팟은 연결 명소가 서비스 대상일 때만 공개한다. 감사 로그에 남는다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN, ErrorCode.SPOT_NOT_FOUND)
    @PatchMapping("/{id}/visibility")
    fun updateVisibility(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "스팟 id", example = "5589")
        @PathVariable("id") id: Long,
        @Valid @RequestBody request: UpdateSpotVisibilityRequest,
    ): ResponseEntity<ApiResponse<SpotAdminResponse>>

    @Operation(
        summary = "겨울 명소 구분 지정",
        description = "스팟의 겨울 명소 구분을 보낸 목록으로 바꾼다. 하나라도 있으면 겨울 명소이고, 빈 배열이면 겨울 명소에서 뺀다. " +
            "트리·눈·일출 명소는 기록할 때 식물과 개화 상태가 선택 항목이 된다. 바뀐 경우에만 감사 로그에 남는다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN, ErrorCode.SPOT_NOT_FOUND)
    @PutMapping("/{id}/winter-categories")
    fun updateWinterCategories(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "스팟 id", example = "5589")
        @PathVariable("id") id: Long,
        @Valid @RequestBody request: UpdateSpotWinterCategoriesRequest,
    ): ResponseEntity<ApiResponse<SpotAdminResponse>>
}
