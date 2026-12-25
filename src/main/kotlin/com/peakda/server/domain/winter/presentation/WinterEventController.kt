package com.peakda.server.domain.winter.presentation

import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.winter.application.SaveWinterTestResultCommand
import com.peakda.server.domain.winter.application.WinterBingoService
import com.peakda.server.domain.winter.application.WinterInviteService
import com.peakda.server.domain.winter.application.WinterTestResultService
import com.peakda.server.domain.winter.presentation.request.IssueWinterInviteRequest
import com.peakda.server.domain.winter.presentation.request.MarkWinterNoticesSeenRequest
import com.peakda.server.domain.winter.presentation.request.SaveWinterTestResultRequest
import com.peakda.server.domain.winter.presentation.response.WinterBingoResponse
import com.peakda.server.domain.winter.presentation.response.WinterInviteAcceptResponse
import com.peakda.server.domain.winter.presentation.response.WinterInviteIssueResponse
import com.peakda.server.domain.winter.presentation.response.WinterInviteResponse
import com.peakda.server.domain.winter.presentation.response.WinterTestResultResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/winter")
class WinterEventController(
    private val testResultService: WinterTestResultService,
    private val bingoService: WinterBingoService,
    private val inviteService: WinterInviteService,
) : WinterEventControllerDocs {

    override fun saveTestResult(
        principal: PrincipalDetails,
        request: SaveWinterTestResultRequest,
    ): ResponseEntity<ApiResponse<WinterTestResultResponse>> {
        val view = testResultService.save(
            SaveWinterTestResultCommand(
                userId = principal.userId(),
                winterType = requireNotNull(request.winterType),
                testedAt = request.testedAt,
                inviteCode = request.inviteCode,
            ),
        )
        return ok(WinterTestResultResponse.from(view))
    }

    override fun startBingo(principal: PrincipalDetails): ResponseEntity<ApiResponse<WinterBingoResponse>> =
        ok(WinterBingoResponse.from(bingoService.start(principal.userId())))

    override fun getBingo(principal: PrincipalDetails): ResponseEntity<ApiResponse<WinterBingoResponse?>> =
        ok(bingoService.get(principal.userId())?.let(WinterBingoResponse::from))

    override fun markNoticesSeen(
        principal: PrincipalDetails,
        request: MarkWinterNoticesSeenRequest,
    ): ResponseEntity<ApiResponse<WinterBingoResponse>> {
        val view = bingoService.markNoticesSeen(principal.userId(), request.seenLineCount, request.togetherMissionKey)
        return ok(WinterBingoResponse.from(view))
    }

    override fun issueInvite(
        principal: PrincipalDetails,
        request: IssueWinterInviteRequest,
    ): ResponseEntity<ApiResponse<WinterInviteIssueResponse>> {
        val invite = inviteService.issue(principal.userId(), requireNotNull(request.missionKey), request.spotId)
        return ok(WinterInviteIssueResponse.from(invite))
    }

    override fun getInvite(code: String): ResponseEntity<ApiResponse<WinterInviteResponse>> =
        ok(WinterInviteResponse.from(inviteService.get(code)))

    override fun acceptInvite(
        principal: PrincipalDetails,
        code: String,
    ): ResponseEntity<ApiResponse<WinterInviteAcceptResponse>> =
        ok(WinterInviteAcceptResponse.from(inviteService.accept(code, principal.userId())))

    private fun PrincipalDetails.userId(): Long = requireNotNull(getUser().id)

    private fun <T> ok(data: T): ResponseEntity<ApiResponse<T>> = ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, data))
}
