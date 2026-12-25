package com.peakda.server.domain.festival.presentation

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.openapi.ApiErrorResponses
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.domain.festival.landmark.presentation.response.LandmarkTimingResponse
import com.peakda.server.domain.festival.presentation.response.FestivalDetailResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam
import java.time.LocalDate

@Tag(name = "Festival", description = "축제 API")
interface FestivalControllerDocs {

    @Operation(
        summary = "축제 상세",
        description = "비로그인으로 조회할 수 있다. 검색엔진·SNS 크롤러가 쿠키 없이 요청하는 공개 상세 화면이다. " +
            "발행된 에디토리얼이 없으면 `editorial = null`이고 축제 기본 정보만 내려간다. 초안 에디토리얼은 노출하지 않는다. " +
            "트리·일출 명소는 관리자가 공개한 것만 조회되고 `landmark` 에 명소 정보를 담는다. " +
            "상태 뱃지·기간 일수는 정규화된 시작·종료일로 서버가 계산한다. " +
            "표시 문자열은 프론트가 포맷한다.",
    )
    @ApiErrorResponses(ErrorCode.FESTIVAL_NOT_FOUND)
    @GetMapping("/{id}")
    fun detail(
        @Parameter(description = "축제 id", example = "101")
        @PathVariable("id") id: Long,
    ): ResponseEntity<ApiResponse<FestivalDetailResponse>>

    @Operation(
        summary = "트리·일출 명소의 날짜별 타이밍",
        description = "비로그인으로 조회할 수 있다. 일출 명소는 해 뜨는 시각·여명·새벽 하늘을, 트리 명소는 일몰·점등 시각을 준다. " +
            "해 시각은 관람 지점 좌표로 서버가 계산한 해발 0m 기준 값이다. " +
            "`date` 를 비우면 일출은 내일(오늘 해가 뜨기 전이면 오늘), 트리는 오늘로 답한다. " +
            "`date` 는 오늘부터 365일 뒤까지다. 축제·행사와 공개하지 않은 명소는 404다.",
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.LANDMARK_NOT_FOUND)
    @GetMapping("/{id}/timing")
    fun timing(
        @Parameter(description = "명소(축제) id", example = "20886")
        @PathVariable("id") id: Long,
        @Parameter(description = "볼 날짜(YYYY-MM-DD)", example = "2027-01-01")
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        date: LocalDate?,
    ): ResponseEntity<ApiResponse<LandmarkTimingResponse>>
}
