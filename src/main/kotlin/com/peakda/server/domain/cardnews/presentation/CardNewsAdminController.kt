package com.peakda.server.domain.cardnews.presentation

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.common.page.toPageResponse
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.cardnews.application.CardNewsAdminService
import com.peakda.server.domain.cardnews.entity.CardNewsStatus
import com.peakda.server.domain.cardnews.entity.CardNewsType
import com.peakda.server.domain.cardnews.presentation.request.SaveCardNewsRequest
import com.peakda.server.domain.cardnews.presentation.response.CardNewsAdminDetailResponse
import com.peakda.server.domain.cardnews.presentation.response.CardNewsAdminSummaryResponse
import com.peakda.server.domain.cardnews.presentation.response.CardNewsIdResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/card-news")
class CardNewsAdminController(
    private val cardNewsAdminService: CardNewsAdminService,
) : CardNewsAdminControllerDocs {

    override fun list(
        status: CardNewsStatus?,
        type: CardNewsType?,
        pageRequest: PageRequest,
    ): ResponseEntity<ApiResponse<PageResponse<CardNewsAdminSummaryResponse>>> {
        val response = cardNewsAdminService.list(status, type, pageRequest.toPageable())
            .map(CardNewsAdminSummaryResponse::from)
            .toPageResponse()
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, response))
    }

    override fun detail(id: Long): ResponseEntity<ApiResponse<CardNewsAdminDetailResponse>> {
        val response = CardNewsAdminDetailResponse.from(cardNewsAdminService.detail(id))
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, response))
    }

    override fun create(
        principal: PrincipalDetails,
        request: SaveCardNewsRequest,
    ): ResponseEntity<ApiResponse<CardNewsIdResponse>> {
        val id = cardNewsAdminService.create(requireNotNull(principal.getUser().id), request.toCommand())
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, CardNewsIdResponse(id)))
    }

    override fun update(
        principal: PrincipalDetails,
        id: Long,
        request: SaveCardNewsRequest,
    ): ResponseEntity<ApiResponse<Unit>> {
        cardNewsAdminService.update(requireNotNull(principal.getUser().id), id, request.toCommand())
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK))
    }

    override fun delete(principal: PrincipalDetails, id: Long): ResponseEntity<ApiResponse<Unit>> {
        cardNewsAdminService.delete(requireNotNull(principal.getUser().id), id)
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK))
    }
}
