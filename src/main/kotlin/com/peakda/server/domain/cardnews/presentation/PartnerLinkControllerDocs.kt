package com.peakda.server.domain.cardnews.presentation

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.openapi.ApiErrorResponses
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable

@Tag(name = "Card News", description = "탐색 카드뉴스 API")
interface PartnerLinkControllerDocs {

    @Operation(
        summary = "제휴 링크 이동",
        description = "클릭(링크 id, 카드뉴스 id, 익명 기기 ID, 시각)을 기록하고 제휴 URL로 302 이동한다. " +
            "기기 ID는 device-id 쿠키이며 없으면 발급한다. 회원 ID는 남기지 않는다. " +
            "비활성 링크, 없는 링크, 발행하지 않았거나 노출 시작 전인 카드뉴스의 링크는 404 다.",
        responses = [ApiResponse(responseCode = "302", description = "제휴 URL로 이동")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.PARTNER_LINK_NOT_FOUND)
    @GetMapping("/{linkId}/go")
    fun go(
        @Parameter(description = "제휴 링크 id", example = "7")
        @PathVariable("linkId") linkId: Long,
        @Parameter(hidden = true) request: HttpServletRequest,
        @Parameter(hidden = true) response: HttpServletResponse,
    ): ResponseEntity<Unit>
}
