package com.peakda.server.domain.collection.presentation

import com.peakda.server.common.response.ApiResponse
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.collection.presentation.response.CollectionFlowerResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/collection/flowers")
class CollectionFlowerController : CollectionFlowerControllerDocs {

    override fun list(): ResponseEntity<ApiResponse<List<CollectionFlowerResponse>>> =
        ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, CATALOG))

    private companion object {
        val CATALOG: List<CollectionFlowerResponse> = CollectionFlower.entries.map(CollectionFlowerResponse::from)
    }
}
