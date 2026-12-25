package com.peakda.server.domain.feed.presentation.v2

import com.peakda.server.domain.spot.application.LegacyReactionCount
import com.peakda.server.domain.feed.application.ReactionOverview
import com.peakda.server.domain.feed.application.ReactionTally
import com.peakda.server.domain.feed.presentation.response.toLegacyResponse
import com.peakda.server.domain.feed.presentation.response.toLegacyFeedRecordResponse
import com.peakda.server.domain.feed.presentation.response.toLegacyFeedRecordSummaryResponse
import com.peakda.server.domain.feed.presentation.v2.response.toFeedRecordResponse
import com.peakda.server.domain.feed.presentation.v2.response.toFeedRecordSummaryResponse
import com.peakda.server.domain.feed.presentation.v2.response.FeedRecordResponse
import com.peakda.server.domain.spot.application.AffiliateLinkView
import com.peakda.server.domain.spot.application.ContentLinkView
import com.peakda.server.domain.spot.application.LegacyReactionOverview
import com.peakda.server.domain.spot.application.PhotoView
import com.peakda.server.domain.spot.application.PlantView
import com.peakda.server.domain.spot.application.SpotRecordView
import com.peakda.server.domain.spot.application.SpotView
import com.peakda.server.domain.spot.application.UserView
import com.peakda.server.domain.spot.entity.AffiliateLinkPlatform
import com.peakda.server.domain.spot.entity.ContentLinkPlatform
import com.peakda.server.domain.spot.entity.ContentLinkType
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.spot.entity.FlowerKey
import com.peakda.server.domain.feed.application.EmojiCatalog
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate

class FeedResponseMapperTest {
    private val catalog = EmojiCatalog()
    private val view = SpotRecordView(
        id = 1024L,
        spot = SpotView(11L, SpotType.ATTRACTION, "남산", "서울", 55L),
        user = UserView(22L, "여행자", "https://cdn.example/avatar.jpg"),
        visitedDate = LocalDate.of(2026, 4, 12),
        bloomStage = null,
        memo = "좋았습니다.",
        contentLink = ContentLinkView("https://example.com/post", ContentLinkPlatform.INSTAGRAM),
        plants = listOf(PlantView(31L, "벚나무")),
        photos = listOf(PhotoView("record/main.jpg", "https://cdn.example/main.jpg", 0, mapOf("main" to "https://cdn.example/main.jpg"))),
        status = SpotRecordStatus.PUBLISHED,
        publishedAt = Instant.parse("2026-04-12T09:00:00Z"),
        createdAt = Instant.parse("2026-04-12T08:00:00Z"),
        updatedAt = Instant.parse("2026-04-12T08:30:00Z"),
        legacyReactions = LegacyReactionOverview(
            counts = listOf(LegacyReactionCount("HEART", 2)),
            myReactions = setOf("HEART"),
        ),
    )

    @Test
    fun `v2 detailed and summary responses preserve neutral record content and expose only emoji reactions`() {
        val overview = ReactionOverview(
            items = listOf(
                ReactionTally("u:1f44d", "👍", 12, true),
                ReactionTally("u:1f44d-1f3fd", "👍🏽", 3, false),
            ),
            hasMore = true,
        )

        val detail = view.toFeedRecordResponse(overview)
        val summary = view.toFeedRecordSummaryResponse(overview)

        assertThat(detail.id).isEqualTo(1024L)
        assertThat(detail.spot.name).isEqualTo("남산")
        assertThat(detail.contentLink?.platform).isEqualTo(ContentLinkPlatform.INSTAGRAM)
        assertThat(detail.photos).hasSize(1)
        assertThat(detail.reactions.items).extracting<String> { it.key }
            .containsExactly("u:1f44d", "u:1f44d-1f3fd")
        assertThat(detail.reactions.items[0].reactedByMe).isTrue()
        assertThat(detail.reactions.hasMore).isTrue()
        assertThat(summary.coverPhoto?.objectKey).isEqualTo("record/main.jpg")
        assertThat(summary.reactions).isEqualTo(detail.reactions)
    }

    @Test
    fun `v2 responses carry the author follow state and default to not following`() {
        val overview = ReactionOverview(items = emptyList(), hasMore = false)

        assertThat(view.toFeedRecordSummaryResponse(overview, following = true).user.following).isTrue()
        assertThat(view.toFeedRecordResponse(overview, following = true).user.following).isTrue()
        assertThat(view.toFeedRecordSummaryResponse(overview).user.following).isFalse()
        assertThat(view.toFeedRecordResponse(overview).user.following).isFalse()
    }

    @Test
    fun `v1 record adapters preserve content and legacy reaction counts`() {
        val detail = view.toLegacyFeedRecordResponse()
        val summary = view.toLegacyFeedRecordSummaryResponse()

        assertThat(detail.spot.id).isEqualTo(view.spot.id)
        assertThat(detail.user.nickname).isEqualTo(view.user.nickname)
        assertThat(detail.contentLink?.url).isEqualTo(view.contentLink?.url)
        assertThat(detail.photos.single().variants).isEqualTo(view.photos.single().variants)
        assertThat(detail.reactions.counts.single().reactionType.name).isEqualTo("HEART")
        assertThat(detail.reactions.counts.single().count).isEqualTo(2L)
        assertThat(detail.reactions.myReactions.single().name).isEqualTo("HEART")
        assertThat(summary.reactions).isEqualTo(detail.reactions)
        assertThat(summary.coverPhoto).isEqualTo(detail.photos.first())
        assertThat(summary.photos).isEqualTo(detail.photos)
    }

    @Test
    fun `v1 adapter keeps legacy enum response and never exposes arbitrary v2 emoji`() {
        val overview = ReactionOverview(
            items = listOf(
                ReactionTally("u:2764-fe0f", "❤️", 5, true),
                ReactionTally("u:1f44d", "👍", 99, true),
            ),
            hasMore = true,
        )

        val response = overview.toLegacyResponse(1024L, catalog)

        assertThat(response.recordId).isEqualTo(1024L)
        assertThat(response.counts).hasSize(1)
        assertThat(response.counts.single().reactionType.name).isEqualTo("HEART")
        assertThat(response.myReactions).containsExactly(com.peakda.server.domain.spot.entity.ReactionType.HEART)
    }

    @Test
    fun `v2 응답은 식물의 꽃 키와 사진 크기를 목록과 상세에 같이 준다`() {
        val overview = ReactionOverview(emptyList(), false)
        val tagged = view.copy(
            plants = listOf(
                PlantView(31L, "벚나무", CollectionFlower.CHERRY, FlowerKey.CHERRY),
                PlantView(32L, "겹벚꽃", null, FlowerKey.DOUBLE_CHERRY),
                PlantView(33L, "이름 모를 꽃"),
            ),
            photos = listOf(
                PhotoView("record/main.jpg", "https://cdn.example/main.jpg", 0, mapOf("main" to "https://cdn.example/main.jpg"), 1200, 1600),
                PhotoView("record/legacy.jpg", "https://cdn.example/legacy.jpg", 1, emptyMap()),
            ),
        )

        val detail = tagged.toFeedRecordResponse(overview)
        val summary = tagged.toFeedRecordSummaryResponse(overview)

        listOf(detail.plants, summary.plants).forEach { plants ->
            assertThat(plants.map { Triple(it.name, it.collectionFlower, it.flowerKey) }).containsExactly(
                Triple("벚나무", CollectionFlower.CHERRY, FlowerKey.CHERRY),
                Triple("겹벚꽃", null, FlowerKey.DOUBLE_CHERRY),
                Triple("이름 모를 꽃", null, null),
            )
        }
        listOf(detail.photos, summary.photos).forEach { photos ->
            assertThat(photos.map { it.width to it.height }).containsExactly(1200 to 1600, null to null)
        }
        assertThat(summary.coverPhoto?.width).isEqualTo(1200)
        assertThat(summary.coverPhoto?.height).isEqualTo(1600)
    }

    @Test
    fun `v2 응답은 일반 링크의 광고·협찬 표시와 제휴 상품 링크를 목록과 상세에 같이 준다`() {
        val overview = ReactionOverview(emptyList(), false)
        val linked = view.copy(
            contentLink = ContentLinkView("https://youtu.be/x", ContentLinkPlatform.YOUTUBE, ContentLinkType.SPONSORED),
            affiliateLink = AffiliateLinkView("https://coupa.ng/abc", AffiliateLinkPlatform.COUPANG, "캠핑 의자"),
        )

        val detail = linked.toFeedRecordResponse(overview)
        val summary = linked.toFeedRecordSummaryResponse(overview)

        val expectedLink = FeedRecordResponse.ContentLink("https://youtu.be/x", ContentLinkPlatform.YOUTUBE, ContentLinkType.SPONSORED)
        val expectedAffiliate = FeedRecordResponse.AffiliateLink("https://coupa.ng/abc", AffiliateLinkPlatform.COUPANG, "캠핑 의자")
        assertThat(detail.contentLink).isEqualTo(expectedLink)
        assertThat(summary.contentLink).isEqualTo(expectedLink)
        assertThat(detail.affiliateLink).isEqualTo(expectedAffiliate)
        assertThat(summary.affiliateLink).isEqualTo(expectedAffiliate)
        assertThat(view.toFeedRecordSummaryResponse(overview).affiliateLink).isNull()
    }
}
