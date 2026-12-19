package com.peakda.server.domain.spot.application

import com.peakda.server.domain.spot.entity.BloomStage
import com.peakda.server.domain.spot.entity.ContentLinkType
import java.time.LocalDate

data class UpdateSpotRecordCommand(
    val recordId: Long,
    val userId: Long,
    val visitedDate: LocalDate?,
    val bloomStage: BloomStage?,
    val memo: String?,
    val contentLinkUrl: String?,
    val plantIds: List<Long>?,
    val photoKeys: List<String>?,
    val contentLinkType: ContentLinkType? = null,
    val affiliateLinkUrl: String? = null,
    val affiliateProductName: String? = null,
) {
    val linkChange: SpotRecordLinkChange
        get() = SpotRecordLinkChange(contentLinkUrl, contentLinkType, affiliateLinkUrl, affiliateProductName)
}
