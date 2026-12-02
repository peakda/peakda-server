package com.peakda.server.domain.collection.presentation

import com.peakda.server.common.response.ApiResponse
import com.peakda.server.domain.collection.presentation.response.CollectionFlowerResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping

@Tag(name = "Collection", description = "계절 도감 API")
interface CollectionFlowerControllerDocs {

    @Operation(
        summary = "도감 꽃 목록",
        description = "계절 도감과 피드 꽃 필터 시트(SCR-023c)가 쓰는 꽃 19종을 계절 순 고정 순서로 조회한다. 비로그인 조회가 가능하다.",
    )
    @GetMapping
    fun list(): ResponseEntity<ApiResponse<List<CollectionFlowerResponse>>>
}
