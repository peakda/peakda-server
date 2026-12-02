package com.peakda.server.domain.collection.presentation

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.collection.application.CollectionService
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.collection.presentation.response.CollectionFlowerRecordsResponse
import com.peakda.server.domain.collection.presentation.response.CollectionSummaryResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/users")
class CollectionController(
    private val collectionService: CollectionService,
) : CollectionControllerDocs {

    override fun summary(
        principal: PrincipalDetails,
        userId: Long,
        year: Int?,
    ): ResponseEntity<ApiResponse<CollectionSummaryResponse>> {
        val view = collectionService.summary(userId, year)
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, CollectionSummaryResponse.from(view)))
    }

    override fun flowerRecords(
        principal: PrincipalDetails,
        userId: Long,
        flower: CollectionFlower,
        year: Int?,
        pageRequest: PageRequest,
    ): ResponseEntity<ApiResponse<CollectionFlowerRecordsResponse>> {
        val viewerId = requireNotNull(principal.getUser().id)
        val view = collectionService.flowerRecords(userId, viewerId, flower, year, pageRequest)
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, CollectionFlowerRecordsResponse.from(view)))
    }
}
