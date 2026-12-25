package com.peakda.server.domain.spot.presentation

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.openapi.ApiErrorResponses
import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.domain.spot.entity.WinterCategory
import com.peakda.server.domain.spot.presentation.response.WinterSpotResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springdoc.core.annotations.ParameterObject
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.RequestParam

@Tag(name = "Spot", description = "스팟 (지도/검색 단위) API")
interface WinterSpotControllerDocs {

    @Operation(
        summary = "겨울 명소 목록",
        description = "관리자가 겨울 명소로 지정한 공개 스팟을 이름순으로 조회한다. 구분을 주면 그 구분의 스팟만 조회한다. 비로그인도 쓸 수 있다.",
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST)
    @GetMapping
    fun list(
        @Parameter(description = "구분 (TREE 트리, SNOW 눈, SUNRISE 일출, WINTER 그 밖의 겨울 명소). 없으면 전체", example = "TREE")
        @RequestParam(name = "category", required = false) category: WinterCategory?,
        @ParameterObject @Valid @ModelAttribute pageRequest: PageRequest,
    ): ResponseEntity<ApiResponse<PageResponse<WinterSpotResponse>>>
}
