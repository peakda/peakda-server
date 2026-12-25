package com.peakda.server.domain.festival.landmark.presentation

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.openapi.ApiErrorResponses
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.festival.landmark.presentation.request.LinkLandmarkSpotRequest
import com.peakda.server.domain.festival.landmark.presentation.response.LandmarkSpotResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody

@Tag(name = "Landmark Admin", description = "트리·일출 명소 관리자 API")
interface LandmarkSpotAdminControllerDocs {

    @Operation(
        summary = "명소에 기존 기록 스팟 연결",
        description = "찜과 기록에 쓸 공개 스팟을 관리자가 골라 연결한다. 이미 연결돼 있으면 바꾼다. " +
            "연결한 스팟에는 명소 종류에 맞는 겨울 구분(TREE·SUNRISE)이 더해진다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(
        ErrorCode.INVALID_REQUEST,
        ErrorCode.UNAUTHORIZED,
        ErrorCode.FORBIDDEN,
        ErrorCode.LANDMARK_NOT_FOUND,
        ErrorCode.SPOT_NOT_FOUND,
        ErrorCode.LANDMARK_SPOT_UNAVAILABLE,
    )
    @PutMapping
    fun link(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "명소(축제) id", example = "20886")
        @PathVariable("festivalId") festivalId: Long,
        @Valid @RequestBody request: LinkLandmarkSpotRequest,
    ): ResponseEntity<ApiResponse<LandmarkSpotResponse>>

    @Operation(
        summary = "명소의 기록 스팟 만들기",
        description = "맞는 스팟이 없을 때 쓴다. TourAPI 정보를 불러온 명소는 그 관광지의 스팟에, 나머지는 명소 이름과 좌표로 만든 새 스팟에 연결한다. " +
            "이미 연결돼 있으면 새로 만들지 않고 그 스팟을 돌려준다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(
        ErrorCode.UNAUTHORIZED,
        ErrorCode.FORBIDDEN,
        ErrorCode.LANDMARK_NOT_FOUND,
        ErrorCode.LANDMARK_SPOT_UNAVAILABLE,
    )
    @PostMapping
    fun create(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "명소(축제) id", example = "20886")
        @PathVariable("festivalId") festivalId: Long,
    ): ResponseEntity<ApiResponse<LandmarkSpotResponse>>

    @Operation(
        summary = "명소의 기록 스팟 연결 해제",
        description = "연결만 끊는다. 스팟과 기록, 겨울 구분은 그대로 둔다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.UNAUTHORIZED, ErrorCode.FORBIDDEN, ErrorCode.LANDMARK_NOT_FOUND)
    @DeleteMapping
    fun unlink(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "명소(축제) id", example = "20886")
        @PathVariable("festivalId") festivalId: Long,
    ): ResponseEntity<ApiResponse<Unit>>
}
