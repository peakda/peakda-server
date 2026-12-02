package com.peakda.server.domain.notification.presentation.response

import com.peakda.server.domain.collection.entity.CollectionFlower
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "꽃 소식 알림 구독 목록")
data class FlowerAlertSubscriptionsResponse(
    @field:Schema(description = "구독한 도감 꽃(도감 순서)", example = "[\"SUNFLOWER\", \"CAMELLIA\"]")
    val flowers: List<CollectionFlower>,
)
