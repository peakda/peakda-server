package com.peakda.server.domain.spot.application

import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.spot.entity.AffiliateLinkPlatform
import com.peakda.server.domain.spot.entity.BloomStage
import com.peakda.server.domain.spot.entity.ContentLinkPlatform
import com.peakda.server.domain.spot.entity.ContentLinkType
import com.peakda.server.domain.spot.entity.FlowerKey
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.entity.SpotType
import java.time.Instant
import java.time.LocalDate

data class SpotRecordView(
    val id: Long,
    val spot: SpotView,
    val user: UserView,
    val visitedDate: LocalDate?,
    val bloomStage: BloomStage?,
    val memo: String?,
    val contentLink: ContentLinkView?,
    val plants: List<PlantView>,
    val photos: List<PhotoView>,
    val status: SpotRecordStatus,
    val publishedAt: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val legacyReactions: LegacyReactionOverview,
    val affiliateLink: AffiliateLinkView? = null,
)

data class SpotView(
    val id: Long,
    val type: SpotType,
    val name: String,
    val address: String?,
    val attractionId: Long?,
)

data class UserView(val id: Long, val nickname: String, val profileImageUrl: String?)
data class PlantView(
    val id: Long,
    val name: String,
    val collectionFlower: CollectionFlower? = null,
    val flowerKey: FlowerKey? = null,
)
data class ContentLinkView(val url: String, val platform: ContentLinkPlatform, val type: ContentLinkType? = null)
data class AffiliateLinkView(val url: String, val platform: AffiliateLinkPlatform, val productName: String)
data class PhotoView(
    val objectKey: String,
    val url: String,
    val sortOrder: Int,
    val variants: Map<String, String>,
    val width: Int? = null,
    val height: Int? = null,
)

data class LegacyReactionOverview(
    val counts: List<LegacyReactionCount>,
    val myReactions: Set<String>,
)

data class LegacyReactionCount(val reactionType: String, val count: Long)
