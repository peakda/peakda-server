package com.peakda.server.domain.spot.application

import com.peakda.server.domain.spot.entity.ContentLinkType

data class SpotRecordLinkChange(
    val contentLinkUrl: String? = null,
    val contentLinkType: ContentLinkType? = null,
    val affiliateLinkUrl: String? = null,
    val affiliateProductName: String? = null,
)
