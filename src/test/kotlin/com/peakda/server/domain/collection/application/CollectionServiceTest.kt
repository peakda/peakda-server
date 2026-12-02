package com.peakda.server.domain.collection.application

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.collection.exception.InvalidCollectionYearException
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
import com.peakda.server.domain.user.exception.UserNotFoundException
import com.peakda.server.domain.user.repository.UserRepository
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

/** 계절 도감·꽃별 기록을 실제 PostgreSQL 로 확인한다. 사용자를 새로 만들어 공유 DB 의 다른 기록과 섞이지 않는다. */
@Transactional
class CollectionServiceTest : IntegrationTestSupport() {

    @Autowired lateinit var jdbc: JdbcTemplate
    @Autowired lateinit var users: UserRepository
    @Autowired lateinit var spots: SpotRepository
    @Autowired lateinit var plants: PlantRepository
    @Autowired lateinit var records: SpotRecordRepository
    @Autowired lateinit var assembler: SpotRecordResponseAssembler

    private lateinit var service: CollectionService
    private var author = 0L
    private var viewer = 0L
    private var spotA = 0L
    private var spotB = 0L
    private var cherry = 0L
    private var cherryDouble = 0L
    private var maple = 0L
    private var unmapped = 0L

    @BeforeEach
    fun setUp() {
        service = CollectionService(users, records, assembler, Clock.fixed(TODAY.atStartOfDay(KST).toInstant(), KST))
        author = saveUser("C작성자")
        viewer = saveUser("C보는이")
        spotA = spots.saveAndFlush(Spot(SpotType.LOCAL, name = "진해 여좌천", latitude = 35.1, longitude = 128.6)).id!!
        spotB = spots.saveAndFlush(Spot(SpotType.LOCAL, name = "C 다른 스팟", latitude = 37.5, longitude = 127.0)).id!!
        cherry = savePlant("C cherry", CollectionFlower.CHERRY)
        cherryDouble = savePlant("C double cherry", CollectionFlower.CHERRY)
        maple = savePlant("C maple", CollectionFlower.MAPLE)
        unmapped = savePlant("C unmapped", null)
    }

    @Test
    fun `그 해 게시 기록에 태깅된 꽃만 수집하고 기록 하나의 여러 꽃은 각각 채운다`() {
        saveRecord(spotA, SpotRecordStatus.PUBLISHED, LocalDate.of(2026, 3, 28), cherry, maple)
        saveRecord(spotA, SpotRecordStatus.PUBLISHED, LocalDate.of(2026, 4, 2), cherryDouble, unmapped)
        saveRecord(spotA, SpotRecordStatus.DRAFT, LocalDate.of(2026, 7, 1), savePlant("C draft lotus", CollectionFlower.LOTUS))
        saveRecord(spotA, SpotRecordStatus.HIDDEN, LocalDate.of(2026, 7, 2), savePlant("C hidden sunflower", CollectionFlower.SUNFLOWER))
        saveRecord(spotA, SpotRecordStatus.PUBLISHED, LocalDate.of(2025, 12, 20), savePlant("C camellia", CollectionFlower.CAMELLIA))
        saveRecord(spotA, SpotRecordStatus.PUBLISHED, LocalDate.of(2023, 5, 1), savePlant("C azalea", CollectionFlower.AZALEA))

        val thisYear = service.summary(author, null)
        val lastYear = service.summary(author, 2025)

        assertThat(thisYear.year).isEqualTo(2026)
        assertThat(thisYear.collected).containsExactlyInAnyOrder(CollectionFlower.CHERRY, CollectionFlower.MAPLE)
        assertThat(thisYear.years).containsExactly(2026, 2025, 2023)
        assertThat(lastYear.collected).containsExactly(CollectionFlower.CAMELLIA)
    }

    @Test
    fun `기록이 없어도 올해 칩과 빈 도감을 준다`() {
        val summary = service.summary(viewer, null)

        assertThat(summary.collected).isEmpty()
        assertThat(summary.years).containsExactly(2026)
    }

    @Test
    fun `꽃별 기록은 그 해 방문일 최신순이고 첫 기록은 가장 이른 방문이다`() {
        val first = saveRecord(spotA, SpotRecordStatus.PUBLISHED, LocalDate.of(2026, 3, 28), cherry)
        val second = saveRecord(spotB, SpotRecordStatus.PUBLISHED, LocalDate.of(2026, 4, 2), cherry, cherryDouble)
        val third = saveRecord(spotB, SpotRecordStatus.PUBLISHED, LocalDate.of(2026, 4, 9), cherryDouble)
        saveRecord(spotB, SpotRecordStatus.PUBLISHED, LocalDate.of(2026, 4, 10), maple)
        saveRecord(spotB, SpotRecordStatus.DRAFT, LocalDate.of(2026, 4, 11), cherry)
        val lastYear = saveRecord(spotB, SpotRecordStatus.PUBLISHED, LocalDate.of(2025, 4, 1), cherry)

        val page0 = service.flowerRecords(author, viewer, CollectionFlower.CHERRY, null, PageRequest(page = 0, size = 2))
        val page1 = service.flowerRecords(author, viewer, CollectionFlower.CHERRY, null, PageRequest(page = 1, size = 2))
        val previous = service.flowerRecords(author, viewer, CollectionFlower.CHERRY, 2025, PageRequest())

        assertThat(page0.records.content.map { it.id }).containsExactly(third, second)
        assertThat(page0.records.totalElements).isEqualTo(3)
        assertThat(page0.records.hasNext).isTrue()
        assertThat(page1.records.content.map { it.id }).containsExactly(first)
        assertThat(page0.firstRecord?.id).isEqualTo(first)
        assertThat(page0.firstRecord?.spot?.name).isEqualTo("진해 여좌천")
        assertThat(page1.firstRecord?.id).isEqualTo(first)
        assertThat(page0.years).containsExactly(2026, 2025)
        assertThat(previous.records.content.map { it.id }).containsExactly(lastYear)
    }

    @Test
    fun `그 해 그 꽃 기록이 없으면 빈 목록과 null 첫 기록을 준다`() {
        val empty = service.flowerRecords(author, viewer, CollectionFlower.SUNFLOWER, null, PageRequest())

        assertThat(empty.records.content).isEmpty()
        assertThat(empty.records.totalElements).isZero()
        assertThat(empty.firstRecord).isNull()
        assertThat(empty.years).containsExactly(2026)
    }

    @Test
    fun `연도는 2000년부터 올해까지만 받고 없는 사용자는 찾을 수 없다`() {
        listOf(1999, 2027).forEach { year ->
            assertThatThrownBy { service.summary(author, year) }.isInstanceOf(InvalidCollectionYearException::class.java)
            assertThatThrownBy { service.flowerRecords(author, viewer, CollectionFlower.CHERRY, year, PageRequest()) }
                .isInstanceOf(InvalidCollectionYearException::class.java)
        }
        assertThatThrownBy { service.summary(Long.MAX_VALUE, null) }.isInstanceOf(UserNotFoundException::class.java)
    }

    private fun saveUser(nickname: String): Long =
        users.saveAndFlush(User(OAuth2LoginType.KAKAO, "c-$nickname", nickname)).id!!

    private fun savePlant(name: String, flower: CollectionFlower?): Long =
        plants.saveAndFlush(Plant(name, status = PlantStatus.ACTIVE, collectionFlower = flower)).id!!

    private fun saveRecord(spotId: Long, status: SpotRecordStatus, visitedDate: LocalDate, vararg plantIds: Long): Long {
        val publishedAt = if (status == SpotRecordStatus.DRAFT) null else java.sql.Timestamp.valueOf(visitedDate.atStartOfDay())
        val id = jdbc.queryForObject(
            """
                insert into spot_records (spot_id, user_id, visited_date, memo, status, published_at, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, now(), now())
                returning id
            """.trimIndent(),
            Long::class.java, spotId, author, visitedDate, "c", status.name, publishedAt,
        )!!
        plantIds.forEach { jdbc.update("insert into spot_record_plants (spot_record_id, plant_id) values (?, ?)", id, it) }
        return id
    }

    private companion object {
        val KST: ZoneId = ZoneId.of("Asia/Seoul")
        val TODAY: LocalDate = LocalDate.of(2026, 12, 2)
    }
}
