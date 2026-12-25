package com.peakda.server.domain.explore.presentation.response

import com.peakda.server.domain.explore.presentation.response.ExploreResponse.ExploreFestivalItem
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "진행 중이거나 곧 시작하는 탐색 축제 전체 목록")
data class ExploreFestivalListResponse(
    @field:Schema(description = "고정, 진행 중(종료일 가까운 순), 시작 전(시작일 가까운 순) 다음에 일정 미정 행사(시작일 가까운 순)")
    val items: List<ExploreFestivalItem>,
)
