package com.peakda.server.domain.feed.application

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.feed.entity.FeedFilter
import com.peakda.server.domain.spot.application.SpotRecordResponseAssembler
import com.peakda.server.domain.spot.entity.Plant
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.repository.PlantRepository
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import com.peakda.server.domain.spot.repository.SpotRepository
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.repository.BlockRepository
import com.peakda.server.domain.user.repository.FollowRepository
import com.peakda.server.domain.user.repository.UserFavoriteCategoryRepository
import com.peakda.server.domain.user.repository.UserRepository
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * 꽃 필터 피드와 이번 시즌 상태를 실제 PostgreSQL 로 확인한다.
 * 공유 DB 에 다른 기록이 있어도 깨지지 않도록 이 테스트가 만든 기록만 골라 비교하거나, 다른 데이터가 없는 먼 미래 날짜를 쓴다.
 */
@Transactional
class FeedFlowerFilterQueryTest : IntegrationTestSupport() {

    @Autowired lateinit var feedService: FeedService
    @Autowired lateinit var jdbc: JdbcTemplate
    @Autowired lateinit var users: UserRepository
    @Autowired lateinit var spots: SpotRepository
    @Autowired lateinit var plants: PlantRepository
    @Autowired lateinit var records: SpotRecordRepository
    @Autowired lateinit var follows: FollowRepository
    @Autowired lateinit var blocks: BlockRepository
    @Autowired lateinit var favorites: UserFavoriteCategoryRepository
    @Autowired lateinit var assembler: SpotRecordResponseAssembler

    @Test
    fun `꽃 필터는 그 꽃 식물이 태깅된 게시 기록만 차단 작성자를 빼고 중복 없이 최신순으로 준다`() {
        val author = saveUser("F1작성자")
        val blockedAuthor = saveUser("F1차단됨")
        val viewer = saveUser("F1보는이")
        val spotId = saveSpot("F1 spot")
        val mapleA = savePlant("F1 maple A", CollectionFlower.MAPLE)
        val mapleB = savePlant("F1 maple B", CollectionFlower.MAPLE)
        val ginkgo = savePlant("F1 ginkgo", CollectionFlower.GINKGO)
        val unmapped = savePlant("F1 unmapped", null)

        val mapleOnly = saveRecord(spotId, author, SpotRecordStatus.PUBLISHED, 1, null, mapleA)
        val twoMaples = saveRecord(spotId, author, SpotRecordStatus.PUBLISHED, 2, null, mapleA, mapleB)
        val ginkgoOnly = saveRecord(spotId, author, SpotRecordStatus.PUBLISHED, 3, null, ginkgo)
        val draft = saveRecord(spotId, author, SpotRecordStatus.DRAFT, 4, null, mapleA)
        val hidden = saveRecord(spotId, author, SpotRecordStatus.HIDDEN, 5, null, mapleA)
        val blocked = saveRecord(spotId, blockedAuthor, SpotRecordStatus.PUBLISHED, 6, null, mapleA)
        val unmappedOnly = saveRecord(spotId, author, SpotRecordStatus.PUBLISHED, 7, null, unmapped)
        val mapleAndGinkgo = saveRecord(spotId, author, SpotRecordStatus.PUBLISHED, 8, null, ginkgo, mapleB)
        val fixture = setOf(mapleOnly, twoMaples, ginkgoOnly, draft, hidden, blocked, unmappedOnly, mapleAndGinkgo)
        block(viewer, blockedAuthor)

        assertThat(fixtureIds(viewer, CollectionFlower.MAPLE, fixture)).containsExactly(mapleAndGinkgo, twoMaples, mapleOnly)
        assertThat(fixtureIds(null, CollectionFlower.MAPLE, fixture)).containsExactly(mapleAndGinkgo, blocked, twoMaples, mapleOnly)
        assertThat(fixtureIds(viewer, CollectionFlower.GINKGO, fixture)).containsExactly(mapleAndGinkgo, ginkgoOnly)
    }

    @Test
    fun `꽃 필터 페이지는 DB 에서 나누고 전체 개수는 같은 조건이다`() {
        val author = saveUser("F2작성자")
        val spotId = saveSpot("F2 spot")
        // 공유 DB 의 다른 행과 섞이지 않도록 이 테스트에서만 쓰는 꽃으로 연결한다(트랜잭션과 함께 롤백된다).
        jdbc.update("update plants set collection_flower = null where collection_flower = ?", ISOLATED.name)
        val plant = savePlant("F2 isolated", ISOLATED)
        val ids = (1..5).map { saveRecord(spotId, author, SpotRecordStatus.PUBLISHED, it, null, plant) }.reversed()

        val first = feedService.list(null, FeedFilter.ALL, PageRequest(page = 0, size = 2), ISOLATED)
        val last = feedService.list(null, FeedFilter.ALL, PageRequest(page = 2, size = 2), ISOLATED)

        assertThat(first.content.map { it.id }).isEqualTo(ids.take(2))
        assertThat(first.totalElements).isEqualTo(5)
        assertThat(first.hasNext).isTrue()
        assertThat(last.content.map { it.id }).isEqualTo(ids.drop(4))
        assertThat(last.hasNext).isFalse()
    }

    @Test
    fun `꽃 필터는 관심 식물·팔로잉 탭과 함께 쓸 수 없다`() {
        val viewer = saveUser("F3보는이")

        listOf(FeedFilter.INTEREST, FeedFilter.FOLLOWING).forEach { filter ->
            assertThatThrownBy { feedService.list(viewer, filter, PageRequest(), CollectionFlower.MAPLE) }
                .isInstanceOf(InvalidFeedFilterException::class.java)
        }
    }

    @Test
    fun `팔로우 중인 작성자만 돌려준다`() {
        val viewer = saveUser("F4보는이")
        val followed = saveUser("F4팔로우")
        val other = saveUser("F4다른이")
        jdbc.update(
            "insert into follows (follower_id, following_id, created_at, updated_at) values (?, ?, now(), now())",
            viewer, followed,
        )

        assertThat(feedService.followingAuthorIds(viewer, listOf(followed, other, viewer, followed))).containsExactly(followed)
        assertThat(feedService.followingAuthorIds(null, listOf(followed))).isEmpty()
        assertThat(feedService.followingAuthorIds(viewer, emptyList())).isEmpty()
    }

    @Test
    fun `이번 시즌 방문 기록이 있으면 true 이고 기간 밖 기록만 있으면 false 다`() {
        val author = saveUser("F5작성자")
        val spotId = saveSpot("F5 spot")
        val cherry = savePlant("F5 cherry", CollectionFlower.CHERRY)
        // 벚꽃 평년 절정 3/25~4/15. 다른 테스트 데이터가 없는 먼 해(2091)를 쓴다.
        saveRecord(spotId, author, SpotRecordStatus.PUBLISHED, 1, LocalDate.of(2090, 4, 1), cherry)
        saveRecord(spotId, author, SpotRecordStatus.PUBLISHED, 2, LocalDate.of(2091, 3, 24), cherry)
        saveRecord(spotId, author, SpotRecordStatus.DRAFT, 3, LocalDate.of(2091, 4, 1), cherry)

        val before = serviceAt(LocalDate.of(2091, 3, 1)).season(CollectionFlower.CHERRY)
        assertThat(before.window?.start).isEqualTo(LocalDate.of(2091, 3, 25))
        assertThat(before.window?.end).isEqualTo(LocalDate.of(2091, 4, 15))
        assertThat(before.inSeason).isFalse()
        assertThat(before.hasCurrentSeasonRecords).isFalse()

        saveRecord(spotId, author, SpotRecordStatus.PUBLISHED, 4, LocalDate.of(2091, 4, 15), cherry)
        val during = serviceAt(LocalDate.of(2091, 4, 15)).season(CollectionFlower.CHERRY)
        assertThat(during.inSeason).isTrue()
        assertThat(during.hasCurrentSeasonRecords).isTrue()
    }

    @Test
    fun `평년 기간이 없는 꽃은 기간과 기록 여부가 null 이다`() {
        val season = serviceAt(LocalDate.of(2091, 4, 1)).season(CollectionFlower.TULIP)

        assertThat(season.window).isNull()
        assertThat(season.inSeason).isFalse()
        assertThat(season.hasCurrentSeasonRecords).isNull()
    }

    private fun serviceAt(today: LocalDate): FeedService = FeedService(
        records, follows, blocks, favorites, assembler,
        Clock.fixed(today.atStartOfDay(KST).toInstant(), KST),
    )

    private fun fixtureIds(viewer: Long?, flower: CollectionFlower, fixture: Set<Long>): List<Long> =
        feedService.list(viewer, FeedFilter.ALL, PageRequest(page = 0, size = 50), flower).content
            .map { it.id }
            .filter { it in fixture }

    private fun saveUser(nickname: String): Long =
        users.saveAndFlush(User(OAuth2LoginType.KAKAO, "f-$nickname", nickname)).id!!

    private fun saveSpot(name: String): Long =
        spots.saveAndFlush(Spot(SpotType.LOCAL, name = name, latitude = 37.5, longitude = 127.0)).id!!

    private fun savePlant(name: String, flower: CollectionFlower?): Long =
        plants.saveAndFlush(Plant(name, status = PlantStatus.ACTIVE, collectionFlower = flower)).id!!

    /** 작성 시각을 고정해 정렬이 동률 없이 결정되게 한다. */
    private fun saveRecord(
        spotId: Long,
        userId: Long,
        status: SpotRecordStatus,
        order: Int,
        visitedDate: LocalDate?,
        vararg plantIds: Long,
    ): Long {
        val createdAt = java.sql.Timestamp.from(BASE.plusSeconds(order.toLong()))
        val publishedAt = if (status == SpotRecordStatus.DRAFT) null else createdAt
        val id = jdbc.queryForObject(
            """
                insert into spot_records (spot_id, user_id, visited_date, memo, status, published_at, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?)
                returning id
            """.trimIndent(),
            Long::class.java, spotId, userId, visitedDate, "f-$order", status.name, publishedAt, createdAt, createdAt,
        )!!
        plantIds.forEach { jdbc.update("insert into spot_record_plants (spot_record_id, plant_id) values (?, ?)", id, it) }
        return id
    }

    private fun block(blocker: Long, blocked: Long) {
        jdbc.update(
            "insert into user_blocks (blocker_id, blocked_id, created_at, updated_at) values (?, ?, now(), now())",
            blocker, blocked,
        )
    }

    private companion object {
        val BASE: Instant = Instant.parse("2032-01-01T00:00:00Z")
        val KST: ZoneId = ZoneId.of("Asia/Seoul")
        val ISOLATED = CollectionFlower.BUCKWHEAT
    }
}
