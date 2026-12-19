package com.peakda.server.domain.feed.presentation.v2.response

import com.peakda.server.domain.feed.application.ReactionOverview
import com.peakda.server.domain.feed.application.ReactionPage
import com.peakda.server.domain.feed.application.ReactionState
import com.peakda.server.domain.feed.application.ReactionTally
import com.peakda.server.domain.spot.application.AffiliateLinkView
import com.peakda.server.domain.spot.application.PhotoView
import com.peakda.server.domain.spot.application.PlantView
import com.peakda.server.domain.spot.application.SpotRecordView

fun ReactionTally.toResponse() = ReactionItemResponse(key, emoji, count, reactedByMe)
fun ReactionOverview.toResponse() = ReactionOverviewResponse(items.map { it.toResponse() }, hasMore)
fun ReactionState.toResponse() = ReactionStateResponse(recordId, key, emoji, count, reactedByMe)
fun ReactionPage.toResponse() = ReactionPageResponse(items.map { it.toResponse() }, hasMore, nextAfterKey)

fun SpotRecordView.toFeedRecordResponse(reactions: ReactionOverview, following: Boolean = false) = FeedRecordResponse(
    id = id,
    spot = FeedRecordResponse.SpotSummary(spot.id, spot.type, spot.name, spot.address, spot.attractionId),
    user = FeedRecordResponse.UserSummary(user.id, user.nickname, user.profileImageUrl, following),
    visitedDate = visitedDate,
    bloomStage = bloomStage,
    memo = memo,
    contentLink = contentLink?.let { FeedRecordResponse.ContentLink(it.url, it.platform, it.type) },
    affiliateLink = affiliateLink?.toFeedAffiliateLink(),
    plants = plants.map { it.toFeedPlantSummary() },
    photos = photos.map { it.toFeedPhotoEntry() },
    status = status,
    publishedAt = publishedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
    reactions = reactions.toResponse(),
)

fun SpotRecordView.toFeedRecordSummaryResponse(
    reactions: ReactionOverview,
    following: Boolean = false,
): FeedRecordSummaryResponse {
    val photoEntries = photos.map { it.toFeedPhotoEntry() }
    return FeedRecordSummaryResponse(
        id = id,
        spotId = spot.id,
        spotName = spot.name,
        user = FeedRecordResponse.UserSummary(user.id, user.nickname, user.profileImageUrl, following),
        visitedDate = visitedDate,
        bloomStage = bloomStage,
        memo = memo,
        contentLink = contentLink?.let { FeedRecordResponse.ContentLink(it.url, it.platform, it.type) },
        affiliateLink = affiliateLink?.toFeedAffiliateLink(),
        plants = plants.map { it.toFeedPlantSummary() },
        coverPhoto = photoEntries.firstOrNull(),
        photos = photoEntries,
        status = status,
        publishedAt = publishedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
        reactions = reactions.toResponse(),
    )
}

private fun PlantView.toFeedPlantSummary() = FeedRecordResponse.PlantSummary(id, name, collectionFlower, flowerKey)

private fun PhotoView.toFeedPhotoEntry() = FeedRecordResponse.PhotoEntry(objectKey, url, sortOrder, variants, width, height)

private fun AffiliateLinkView.toFeedAffiliateLink() = FeedRecordResponse.AffiliateLink(url, platform, productName)
