package com.peakda.server.domain.cardnews.presentation

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.common.page.toPageResponse
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.cardnews.application.CardNewsQueryService
import com.peakda.server.domain.cardnews.entity.CardNewsType
import com.peakda.server.domain.cardnews.presentation.response.CardNewsCardResponse
import com.peakda.server.domain.cardnews.presentation.response.CardNewsDetailResponse
import com.peakda.server.domain.cardnews.presentation.response.CardNewsPeakSpotsResponse
import com.peakda.server.domain.cardnews.presentation.response.CardNewsWeeklyResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.time.ZoneId

@RestController
@RequestMapping("/api/card-news")
class CardNewsController(
    private val cardNewsQueryService: CardNewsQueryService,
) : CardNewsControllerDocs {

    override fun list(
        type: CardNewsType?,
        pageRequest: PageRequest,
    ): ResponseEntity<ApiResponse<PageResponse<CardNewsCardResponse>>> {
        val response = cardNewsQueryService.archive(type, LocalDate.now(KST), pageRequest.toPageable())
            .map(CardNewsCardResponse::from)
            .toPageResponse()
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, response))
    }

    override fun detail(principal: PrincipalDetails?, id: Long): ResponseEntity<ApiResponse<CardNewsDetailResponse>> {
        val view = cardNewsQueryService.detail(id, principal?.getUser()?.id, LocalDate.now(KST))
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, CardNewsDetailResponse.from(view)))
    }

    override fun peakSpots(principal: PrincipalDetails?): ResponseEntity<ApiResponse<CardNewsPeakSpotsResponse>> {
        val views = cardNewsQueryService.peakSpots(principal?.getUser()?.id, LocalDate.now(KST))
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, CardNewsPeakSpotsResponse.from(views)))
    }

    override fun weeklyRecommendations(year: Int?): ResponseEntity<ApiResponse<CardNewsWeeklyResponse>> {
        val view = cardNewsQueryService.weeklyRecommendations(year, LocalDate.now(KST))
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, CardNewsWeeklyResponse.from(view)))
    }

    companion object {
        private val KST = ZoneId.of("Asia/Seoul")
    }
}
