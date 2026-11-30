package com.peakda.server.domain.seasonal.application

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.search.application.SearchService
import com.peakda.server.domain.seasonal.entity.BloomCategory
import com.peakda.server.domain.seasonal.entity.BloomStatus
import com.peakda.server.domain.spot.application.SpotPreviewService
import com.peakda.server.domain.spot.entity.BloomStage
import com.peakda.server.domain.spot.entity.Plant
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.repository.PlantRepository
import com.peakda.server.domain.spot.repository.SpotRepository
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.repository.UserRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.annotation.Transactional
import java.sql.Timestamp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * 동네형 스팟의 개화 신호가 지도 핀·핀 프리뷰·검색 뱃지에서 같은 규칙으로 나오는지 실제 PostgreSQL 로 확인한다.
 *
 * 고정하는 규칙: 게시 기록만, 개화 단계가 있는 기록만, 관측일(방문일, 없으면 작성 시각의 UTC 날짜)이
 * 유효 기간(오늘 KST 기준 maxAgeDays 일, 경계 포함) 안인 기록만 쓴다. 미래 방문일도 유효하다.
 * 스팟+카테고리마다 방문일 → 작성 시각 → id 순으로 가장 최근 기록 한 건이 신호를 정하고,
 * LATE 기록은 ENDED 로 그대로 남는다.
 */
@Transactional
class LocalBloomSignalQueryTest : IntegrationTestSupport() {

    @Autowired lateinit var bloomMap: SpotBloomMapService
    @Autowired lateinit var previews: SpotPreviewService
    @Autowired lateinit var search: SearchService
    @Autowired lateinit var jdbc: JdbcTemplate
    @Autowired lateinit var users: UserRepository
    @Autowired lateinit var spots: SpotRepository
    @Autowired lateinit var plants: PlantRepository
    @Autowired lateinit var properties: LocalSpotBloomProperties

    private val today: LocalDate = LocalDate.now(ZoneId.of("Asia/Seoul"))
    private lateinit var observedFrom: LocalDate
    private var author = 0L
    private var cherry = 0L
    private var forsythia = 0L
    private var uncategorized = 0L

    @BeforeEach
    fun setUp() {
        observedFrom = today.minusDays(properties.maxAgeDays)
        author = users.saveAndFlush(User(OAuth2LoginType.KAKAO, "local-signal-author", "동네신호작성자")).id!!
        cherry = savePlant("local-signal cherry", BloomCategory.CHERRY)
        forsythia = savePlant("local-signal forsythia", BloomCategory.FORSYTHIA)
        uncategorized = savePlant("local-signal uncategorized", null)
    }

    @Test
    fun `동네 스팟 신호는 유효 관측 기록만으로 지도·프리뷰·검색에서 같게 나온다`() {
        val fixture = saveFixture()

        val expected = mapOf(
            fixture.latestPerCategory to listOf(BloomCategory.CHERRY to BloomStatus.ENDED, BloomCategory.FORSYTHIA to BloomStatus.PREPARING),
            fixture.futureVisit to listOf(BloomCategory.CHERRY to BloomStatus.STARTED),
            fixture.tieBreak to listOf(BloomCategory.CHERRY to BloomStatus.STARTED, BloomCategory.FORSYTHIA to BloomStatus.PEAK),
            fixture.noSignal to emptyList(),
            fixture.boundary to listOf(BloomCategory.CHERRY to BloomStatus.PEAK),
        )

        // 지도 핀: 신호가 없는 스팟은 핀이 없다.
        val pins = localPins(categories = null, status = null)
        assertThat(pins).isEqualTo(expected.filterValues { it.isNotEmpty() })
        assertThat(localPins(categories = listOf(BloomCategory.FORSYTHIA), status = null)).isEqualTo(
            mapOf(
                fixture.latestPerCategory to listOf(BloomCategory.FORSYTHIA to BloomStatus.PREPARING),
                fixture.tieBreak to listOf(BloomCategory.FORSYTHIA to BloomStatus.PEAK),
            ),
        )
        assertThat(localPins(categories = null, status = BloomStatus.PEAK)).isEqualTo(
            mapOf(
                fixture.tieBreak to listOf(BloomCategory.FORSYTHIA to BloomStatus.PEAK),
                fixture.boundary to listOf(BloomCategory.CHERRY to BloomStatus.PEAK),
            ),
        )

        // 핀 프리뷰: 신호 전체가 badges, 첫 신호가 대표 badge.
        val preview = previews.preview(fixture.all, categories = null, status = null, lat = null, lng = null, userId = null)
            .items.associateBy { it.spotId }
        assertThat(preview.keys).containsExactlyInAnyOrderElementsOf(fixture.all)
        expected.forEach { (spotId, signals) ->
            val item = preview.getValue(spotId)
            assertThat(item.badges.map { it.category to it.status }).describedAs("spot=$spotId").isEqualTo(signals)
            assertThat(item.badge?.let { it.category to it.status }).describedAs("spot=$spotId").isEqualTo(signals.firstOrNull())
        }
        val cherryPreview = previews.preview(fixture.all, categories = listOf(BloomCategory.CHERRY), status = null, lat = null, lng = null, userId = null)
            .items.associate { it.spotId to it.badges.map { badge -> badge.category to badge.status } }
        assertThat(cherryPreview).isEqualTo(expected.mapValues { (_, signals) -> signals.filter { it.first == BloomCategory.CHERRY } })

        // 검색: 카테고리 없이는 첫 신호가 대표 뱃지, 카테고리 검색은 해당 카테고리 신호가 있는 스팟만.
        val searched = search.searchSpots(null, NAME_PREFIX, PageRequest(page = 0, size = 20)).content
            .associate { it.spotId to it.bloom?.let { badge -> badge.category to badge.status } }
        assertThat(searched).isEqualTo(expected.mapValues { (_, signals) -> signals.firstOrNull() })
        val cherrySearch = search.searchSpots(null, NAME_PREFIX, PageRequest(page = 0, size = 20), BloomCategory.CHERRY)
        assertThat(cherrySearch.content.map { it.spotId to it.bloom?.status }).containsExactly(
            fixture.latestPerCategory to BloomStatus.ENDED,
            fixture.futureVisit to BloomStatus.STARTED,
            fixture.tieBreak to BloomStatus.STARTED,
            fixture.boundary to BloomStatus.PEAK,
        )
        assertThat(cherrySearch.totalElements).isEqualTo(4)
    }

    private fun saveFixture(): Fixture {
        val utcStartOfWindow = observedFrom.atStartOfDay(ZoneOffset.UTC).toInstant()

        // A: 카테고리마다 가장 최근 기록. 최신이 LATE 면 ENDED, 만료·단계 없는 기록은 무시.
        val a = saveSpot("A", 0)
        saveRecord(a, BloomStage.PEAK, today.minusDays(2), cherry)
        saveRecord(a, BloomStage.LATE, today.minusDays(1), cherry)
        saveRecord(a, BloomStage.PEAK, today.minusDays(40), forsythia)
        saveRecord(a, BloomStage.EARLY, visited = null, cherry, createdAt = utcStartOfWindow.minusSeconds(1), extra = forsythia)
        saveRecord(a, BloomStage.EARLY, visited = null, forsythia, createdAt = utcStartOfWindow)
        saveRecord(a, stage = null, visited = today, cherry)

        // B: 미래 방문일도 유효하며 가장 최근으로 본다.
        val b = saveSpot("B", 1)
        saveRecord(b, BloomStage.LATE, today, cherry)
        saveRecord(b, BloomStage.STARTING, today.plusDays(2), cherry)

        // C: 방문일이 같으면 작성 시각, 그것도 같으면 id 가 큰 기록. 여러 식물 태그는 카테고리마다 신호를 낸다.
        val c = saveSpot("C", 2)
        val stamp = Instant.now().minusSeconds(3_600)
        saveRecord(c, BloomStage.PEAK, today.minusDays(3), cherry, createdAt = stamp)
        saveRecord(c, BloomStage.LATE, today.minusDays(3), cherry, createdAt = stamp.plusSeconds(60))
        saveRecord(c, BloomStage.STARTING, today.minusDays(3), cherry, createdAt = stamp.plusSeconds(60))
        saveRecord(c, BloomStage.PEAK, today.minusDays(5), cherry, extra = forsythia)

        // D: 유효한 신호가 하나도 없다.
        val d = saveSpot("D", 3)
        saveRecord(d, BloomStage.PEAK, visited = null, cherry, createdAt = utcStartOfWindow.minusSeconds(1))
        saveRecord(d, BloomStage.PEAK, observedFrom.minusDays(1), cherry)
        saveRecord(d, BloomStage.PEAK, today, cherry, status = SpotRecordStatus.DRAFT)
        saveRecord(d, BloomStage.PEAK, today, cherry, status = SpotRecordStatus.HIDDEN)
        saveRecord(d, BloomStage.PEAK, today, uncategorized)

        // E: 유효 기간 첫날은 포함, 그 전날은 제외.
        val e = saveSpot("E", 4)
        saveRecord(e, BloomStage.PEAK, observedFrom, cherry)
        saveRecord(e, BloomStage.LATE, observedFrom.minusDays(1), forsythia)

        return Fixture(a, b, c, d, e)
    }

    private fun localPins(categories: List<BloomCategory>?, status: BloomStatus?): Map<Long, List<Pair<BloomCategory, BloomStatus>>> =
        bloomMap.map(MIN_LAT, MIN_LAT + 0.01, MIN_LNG, MIN_LNG + 0.01, categories, status, region = null, date = null)
            .pins
            .filter { it.type == SpotType.LOCAL }
            .associate { requireNotNull(it.spotId) to it.blooms.map { slot -> slot.category to slot.status } }

    private fun savePlant(name: String, category: BloomCategory?): Long =
        plants.saveAndFlush(Plant(name, status = PlantStatus.ACTIVE, bloomCategory = category)).id!!

    private fun saveSpot(suffix: String, offset: Int): Long =
        spots.saveAndFlush(
            Spot(
                SpotType.LOCAL,
                name = "$NAME_PREFIX $suffix",
                latitude = MIN_LAT + 0.001 * (offset + 1),
                longitude = MIN_LNG + 0.001 * (offset + 1),
            ),
        ).id!!

    private fun saveRecord(
        spotId: Long,
        stage: BloomStage?,
        visited: LocalDate?,
        plantId: Long,
        createdAt: Instant = Instant.now().minusSeconds(7_200),
        status: SpotRecordStatus = SpotRecordStatus.PUBLISHED,
        extra: Long? = null,
    ): Long {
        val stamp = Timestamp.from(createdAt)
        val publishedAt = if (status == SpotRecordStatus.DRAFT) null else stamp
        val id = jdbc.queryForObject(
            """
                insert into spot_records (spot_id, user_id, visited_date, bloom_stage, memo, status,
                                          published_at, created_at, updated_at)
                values (?, ?, ?, ?, 'local-signal', ?, ?, ?, ?)
                returning id
            """.trimIndent(),
            Long::class.java, spotId, author, visited, stage?.name, status.name, publishedAt, stamp, stamp,
        )!!
        listOfNotNull(plantId, extra).forEach {
            jdbc.update("insert into spot_record_plants (spot_record_id, plant_id) values (?, ?)", id, it)
        }
        return id
    }

    private data class Fixture(
        val latestPerCategory: Long,
        val futureVisit: Long,
        val tieBreak: Long,
        val noSignal: Long,
        val boundary: Long,
    ) {
        val all = listOf(latestPerCategory, futureVisit, tieBreak, noSignal, boundary)
    }

    private companion object {
        const val NAME_PREFIX = "동네신호검증"
        const val MIN_LAT = 34.5
        const val MIN_LNG = 125.5
    }
}
