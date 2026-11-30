package com.peakda.server.domain.feed.application

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.feed.entity.FeedFilter
import com.peakda.server.domain.seasonal.entity.BloomCategory
import com.peakda.server.domain.spot.entity.Plant
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.repository.PlantRepository
import com.peakda.server.domain.spot.repository.SpotRecordPlantRepository
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import com.peakda.server.domain.spot.repository.SpotRepository
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.repository.UserRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * 관심 식물 피드가 관심 카테고리·식물 태그·게시 상태·차단 조건을 조합한 결과를
 * 작성 시각 내림차순으로, 한 기록에 여러 식물이 태깅돼도 한 번만 돌려주는지 실제 PostgreSQL 로 확인한다.
 * 공유 DB 에 다른 행이 있어도 깨지지 않도록 기대값은 전체 기록·태그·식물에서 계산한다.
 */
@Transactional
class FeedInterestQueryTest : IntegrationTestSupport() {

    @Autowired lateinit var feedService: FeedService
    @Autowired lateinit var jdbc: JdbcTemplate
    @Autowired lateinit var users: UserRepository
    @Autowired lateinit var spots: SpotRepository
    @Autowired lateinit var plants: PlantRepository
    @Autowired lateinit var records: SpotRecordRepository
    @Autowired lateinit var recordPlants: SpotRecordPlantRepository

    @Test
    fun `관심 카테고리 식물이 태깅된 게시 기록만 차단 작성자를 빼고 중복 없이 최신순으로 준다`() {
        val author = saveUser("O1작성자")
        val blockedAuthor = saveUser("O1차단됨")
        val cherryViewer = saveUser("O1벚꽃")
        val multiViewer = saveUser("O1여러꽃")
        val spotId = spots.saveAndFlush(Spot(SpotType.LOCAL, name = "O1 spot", latitude = 37.5, longitude = 127.0)).id!!
        val cherryA = savePlant("O1 cherry A", BloomCategory.CHERRY)
        val cherryB = savePlant("O1 cherry B", BloomCategory.CHERRY)
        val forsythia = savePlant("O1 forsythia", BloomCategory.FORSYTHIA)
        val uncategorized = savePlant("O1 uncategorized", null)

        val cherryOnly = saveRecord(spotId, author, SpotRecordStatus.PUBLISHED, 1, cherryA)
        val twoCherries = saveRecord(spotId, author, SpotRecordStatus.PUBLISHED, 2, cherryA, cherryB)
        val forsythiaOnly = saveRecord(spotId, author, SpotRecordStatus.PUBLISHED, 3, forsythia)
        val draft = saveRecord(spotId, author, SpotRecordStatus.DRAFT, 4, cherryA)
        val hidden = saveRecord(spotId, author, SpotRecordStatus.HIDDEN, 5, cherryA)
        val blockedCherry = saveRecord(spotId, blockedAuthor, SpotRecordStatus.PUBLISHED, 6, cherryA)
        val untagged = saveRecord(spotId, author, SpotRecordStatus.PUBLISHED, 7)
        val uncategorizedOnly = saveRecord(spotId, author, SpotRecordStatus.PUBLISHED, 8, uncategorized)
        val cherryAndForsythia = saveRecord(spotId, author, SpotRecordStatus.PUBLISHED, 9, cherryB, forsythia)
        val blockedForsythia = saveRecord(spotId, blockedAuthor, SpotRecordStatus.PUBLISHED, 10, forsythia)
        val fixture = setOf(
            cherryOnly, twoCherries, forsythiaOnly, draft, hidden, blockedCherry,
            untagged, uncategorizedOnly, cherryAndForsythia, blockedForsythia,
        )

        favorite(cherryViewer, BloomCategory.CHERRY)
        block(cherryViewer, blockedAuthor)
        favorite(multiViewer, BloomCategory.CHERRY)
        favorite(multiViewer, BloomCategory.FORSYTHIA)

        assertMatchesExpected(cherryViewer, setOf(BloomCategory.CHERRY), setOf(blockedAuthor))
        assertMatchesExpected(multiViewer, setOf(BloomCategory.CHERRY, BloomCategory.FORSYTHIA), emptySet())

        // 기대값 계산과 별개로, 이 테스트가 만든 기록 중 어떤 것이 나오는지 직접 고정한다.
        assertThat(fixtureIdsIn(cherryViewer, fixture)).containsExactly(cherryAndForsythia, twoCherries, cherryOnly)
        assertThat(fixtureIdsIn(multiViewer, fixture)).containsExactly(
            blockedForsythia, cherryAndForsythia, blockedCherry, forsythiaOnly, twoCherries, cherryOnly,
        )
    }

    @Test
    fun `관심 카테고리가 없거나 해당 식물이 없으면 빈 페이지를 준다`() {
        val author = saveUser("O1빈작성")
        val noFavorite = saveUser("O1무관심")
        val noPlant = saveUser("O1식물없음")
        val spotId = spots.saveAndFlush(Spot(SpotType.LOCAL, name = "O1 empty spot", latitude = 37.5, longitude = 127.0)).id!!
        saveRecord(spotId, author, SpotRecordStatus.PUBLISHED, 1, savePlant("O1 empty cherry", BloomCategory.CHERRY))
        // 공유 DB 상태와 무관하게 "관심 카테고리는 있지만 그 식물이 없음"을 만든다 (테스트 트랜잭션과 함께 롤백된다).
        jdbc.update("update plants set bloom_category = null where bloom_category = ?", EMPTY_CATEGORY.name)
        favorite(noPlant, EMPTY_CATEGORY)

        for (viewer in listOf(noFavorite, noPlant)) {
            val page = feedService.list(viewer, FeedFilter.INTEREST, PageRequest(page = 0, size = 2))
            assertThat(page.content).describedAs("viewer=$viewer").isEmpty()
            assertThat(page.totalElements).describedAs("viewer=$viewer").isZero()
            assertThat(page.hasNext).describedAs("viewer=$viewer").isFalse()
        }
    }

    private fun assertMatchesExpected(viewer: Long, categories: Set<BloomCategory>, blocked: Set<Long>) {
        val plantIds = plants.findAll().filter { it.bloomCategory in categories }.mapNotNull { it.id }.toSet()
        val taggedRecordIds = recordPlants.findAll().filter { it.plantId in plantIds }.map { it.spotRecordId }.toSet()
        val expected = records.findAll()
            .filter { it.id in taggedRecordIds && it.status == SpotRecordStatus.PUBLISHED && it.userId !in blocked }
            .sortedByDescending { it.createdAt }
            .mapNotNull { it.id }
        assertThat(expected).hasSizeGreaterThanOrEqualTo(3)

        val first = feedService.list(viewer, FeedFilter.INTEREST, PageRequest(page = 0, size = 2))
        val second = feedService.list(viewer, FeedFilter.INTEREST, PageRequest(page = 1, size = 2))
        val beyond = feedService.list(viewer, FeedFilter.INTEREST, PageRequest(page = expected.size, size = 1))
        val all = feedService.list(viewer, FeedFilter.INTEREST, PageRequest(page = 0, size = 50))

        val description = "viewer=$viewer categories=$categories"
        assertThat(first.content.map { it.id }).describedAs(description).isEqualTo(expected.take(2))
        assertThat(first.hasNext).describedAs(description).isTrue()
        assertThat(second.content.map { it.id }).describedAs(description).isEqualTo(expected.drop(2).take(2))
        assertThat(beyond.content).describedAs(description).isEmpty()
        assertThat(listOf(first, second, beyond).map { it.totalElements }).describedAs(description)
            .containsOnly(expected.size.toLong())
        if (expected.size <= 50) {
            assertThat(all.content.map { it.id }).describedAs(description).isEqualTo(expected)
        }
    }

    private fun fixtureIdsIn(viewer: Long, fixture: Set<Long>): List<Long> =
        feedService.list(viewer, FeedFilter.INTEREST, PageRequest(page = 0, size = 50)).content
            .map { it.id }
            .filter { it in fixture }

    private fun saveUser(nickname: String): Long =
        users.saveAndFlush(User(OAuth2LoginType.KAKAO, "o1-$nickname", nickname)).id!!

    private fun savePlant(name: String, category: BloomCategory?): Long =
        plants.saveAndFlush(Plant(name, status = PlantStatus.ACTIVE, bloomCategory = category)).id!!

    /** 작성 시각을 고정해 정렬이 동률 없이 결정되게 한다. */
    private fun saveRecord(spotId: Long, userId: Long, status: SpotRecordStatus, order: Int, vararg plantIds: Long): Long {
        val createdAt = java.sql.Timestamp.from(BASE.plusSeconds(order.toLong()))
        val publishedAt = if (status == SpotRecordStatus.DRAFT) null else createdAt
        val id = jdbc.queryForObject(
            """
                insert into spot_records (spot_id, user_id, memo, status, published_at, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?)
                returning id
            """.trimIndent(),
            Long::class.java, spotId, userId, "o1-$order", status.name, publishedAt, createdAt, createdAt,
        )!!
        plantIds.forEach { jdbc.update("insert into spot_record_plants (spot_record_id, plant_id) values (?, ?)", id, it) }
        return id
    }

    private fun favorite(userId: Long, category: BloomCategory) {
        jdbc.update("insert into user_favorite_categories (user_id, category) values (?, ?)", userId, category.name)
    }

    private fun block(blocker: Long, blocked: Long) {
        jdbc.update(
            "insert into user_blocks (blocker_id, blocked_id, created_at, updated_at) values (?, ?, now(), now())",
            blocker, blocked,
        )
    }

    private companion object {
        val BASE: Instant = Instant.parse("2031-01-01T00:00:00Z")
        val EMPTY_CATEGORY = BloomCategory.COSMOS
    }
}
