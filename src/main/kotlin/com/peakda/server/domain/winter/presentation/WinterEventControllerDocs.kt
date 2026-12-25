package com.peakda.server.domain.winter.presentation

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.openapi.ApiErrorResponses
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.winter.presentation.request.IssueWinterInviteRequest
import com.peakda.server.domain.winter.presentation.request.MarkWinterNoticesSeenRequest
import com.peakda.server.domain.winter.presentation.request.SaveWinterTestResultRequest
import com.peakda.server.domain.winter.presentation.response.WinterBingoResponse
import com.peakda.server.domain.winter.presentation.response.WinterInviteAcceptResponse
import com.peakda.server.domain.winter.presentation.response.WinterInviteIssueResponse
import com.peakda.server.domain.winter.presentation.response.WinterInviteResponse
import com.peakda.server.domain.winter.presentation.response.WinterTestResultResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody

@Tag(name = "Winter Event", description = "겨울 이벤트(취향 테스트 × 겨울 빙고) API")
interface WinterEventControllerDocs {

    @Operation(
        summary = "겨울 취향 테스트 결과 저장",
        description = "더 최근 결과만 계정에 저장하고, 시작한 빙고판이 있으면 테스트 칸을 채운다. 초대 코드가 있으면 친구와 연결한다. 마감 뒤에는 결과만 저장한다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED)
    @PutMapping("/test-result")
    fun saveTestResult(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Valid @RequestBody request: SaveWinterTestResultRequest,
    ): ResponseEntity<ApiResponse<WinterTestResultResponse>>

    @Operation(
        summary = "겨울 빙고 시작",
        description = "빙고판을 만들고 이미 한 테스트·찜·기록으로 칸을 채운다. 이미 시작했으면 그 판을 돌려준다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.UNAUTHORIZED, ErrorCode.WINTER_EVENT_ENDED)
    @PostMapping("/bingo")
    fun startBingo(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
    ): ResponseEntity<ApiResponse<WinterBingoResponse>>

    @Operation(summary = "내 겨울 빙고판 조회", description = "시작하지 않았으면 data 가 null 이다.", security = [SecurityRequirement(name = "accessTokenCookie")])
    @ApiErrorResponses(ErrorCode.UNAUTHORIZED)
    @GetMapping("/bingo")
    fun getBingo(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
    ): ResponseEntity<ApiResponse<WinterBingoResponse?>>

    @Operation(summary = "빙고 축하 화면 확인", description = "줄 완성과 함께 칸 완료 소식을 봤다고 표시한다.", security = [SecurityRequirement(name = "accessTokenCookie")])
    @ApiErrorResponses(ErrorCode.INVALID_REQUEST, ErrorCode.UNAUTHORIZED, ErrorCode.WINTER_BINGO_NOT_STARTED)
    @PostMapping("/bingo/notices/seen")
    fun markNoticesSeen(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Valid @RequestBody request: MarkWinterNoticesSeenRequest,
    ): ResponseEntity<ApiResponse<WinterBingoResponse>>

    @Operation(
        summary = "친구 초대 코드 발급",
        description = "같은 칸·명소로 다시 부르면 같은 코드를 준다. 명소 추천은 공개된 겨울 명소만 된다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(
        ErrorCode.INVALID_REQUEST,
        ErrorCode.UNAUTHORIZED,
        ErrorCode.WINTER_INVITE_INVALID,
        ErrorCode.WINTER_BINGO_NOT_STARTED,
        ErrorCode.WINTER_EVENT_ENDED,
    )
    @PostMapping("/invites")
    fun issueInvite(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Valid @RequestBody request: IssueWinterInviteRequest,
    ): ResponseEntity<ApiResponse<WinterInviteIssueResponse>>

    @Operation(summary = "받은 초대 조회", description = "초대한 사람의 닉네임과 유형을 준다. 비로그인도 쓸 수 있다.")
    @ApiErrorResponses(ErrorCode.WINTER_INVITE_NOT_FOUND)
    @GetMapping("/invites/{code}")
    fun getInvite(
        @Parameter(description = "초대 코드") @PathVariable("code") code: String,
    ): ResponseEntity<ApiResponse<WinterInviteResponse>>

    @Operation(
        summary = "초대 수락",
        description = "초대를 내 계정에 연결한다. 취향 맞추기는 두 사람이 모두 테스트했을 때, 명소 추천은 그 명소를 찜했을 때 두 사람의 칸을 채운다. " +
            "먼저 완료한 친구 1명만 인정하고, 같은 기기로 로그인한 계정끼리는 채우지 않는다.",
        security = [SecurityRequirement(name = "accessTokenCookie")],
    )
    @ApiErrorResponses(ErrorCode.UNAUTHORIZED, ErrorCode.WINTER_INVITE_NOT_FOUND, ErrorCode.WINTER_EVENT_ENDED)
    @PostMapping("/invites/{code}/accept")
    fun acceptInvite(
        @Parameter(hidden = true)
        @AuthenticationPrincipal principal: PrincipalDetails,
        @Parameter(description = "초대 코드") @PathVariable("code") code: String,
    ): ResponseEntity<ApiResponse<WinterInviteAcceptResponse>>
}
