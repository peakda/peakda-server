package com.peakda.server.domain.festival.repository

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.festival.application.FestivalExposure
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalEditorial
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.entity.FestivalSeries
import com.peakda.server.domain.festival.entity.FestivalSource
import com.peakda.server.domain.festival.entity.FestivalTheme
import com.peakda.server.domain.seasonal.entity.BloomCategory
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.PageRequest
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

@Transactional
class FestivalRepositoryTest : IntegrationTestSupport() {

    @Autowired
    lateinit var repository: FestivalRepository

    @Autowired
    lateinit var entityManager: EntityManager

    @Autowired
    lateinit var editorialRepository: FestivalEditorialRepository

    @Autowired
    lateinit var seriesRepository: FestivalSeriesRepository

    @BeforeEach
    fun cleanUp() {
        repository.deleteAll()
    }

    @Test
    fun `탐색 후보는 묶음이 있고 기간 안의 축제를 확정, 진행 중 종료일 순, 시작 전 시작일 순으로 준다`() {
        val today = LocalDate.of(2026, 4, 1)
        repository.saveAllAndFlush(
            listOf(
                festival("이미 종료", LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 31), theme = FestivalTheme.FLOWER),
                festival("진행 중", LocalDate.of(2026, 3, 30), LocalDate.of(2026, 4, 2), theme = FestivalTheme.FLOWER),
                festival("종료일 없음 오늘 행사", today, null, theme = FestivalTheme.LIGHT),
                festival("14일 뒤 시작", today.plusDays(14), today.plusDays(20), theme = FestivalTheme.SNOW),
                festival("15일 뒤 시작", today.plusDays(15), today.plusDays(20), theme = FestivalTheme.FLOWER),
                festival("묶음 없음", today, today.plusDays(3)),
                festival("정규화 실패", null, null, theme = FestivalTheme.FLOWER),
                festival("트리", today.minusDays(5), today.plusDays(30), FestivalKind.TREE, FestivalTheme.TREE),
                festival("미정", today.minusDays(5), today.plusDays(1), theme = FestivalTheme.FLOWER).apply { isDateConfirmed = false },
                festival("내일 시작", today.plusDays(1), today.plusDays(40), theme = FestivalTheme.ICE),
                festival("종료일 없는 지난 트리", today.minusDays(9), null, FestivalKind.TREE, FestivalTheme.TREE)
                    .apply { isDateConfirmed = false },
            ),
        )
        publish("트리", "종료일 없는 지난 트리")
        draft("진행 중")
        repository.saveAndFlush(festival("임시 저장 트리", today, today.plusDays(3), FestivalKind.TREE, FestivalTheme.TREE))
            .also { saveEditorial(it, FestivalEditorialStatus.DRAFT) }
        repository.saveAndFlush(festival("에디토리얼 없는 트리", today, today.plusDays(3), FestivalKind.TREE, FestivalTheme.TREE))

        val result = repository.findExploreCandidates(today, today.plusDays(14), null, EXPOSURE, PageRequest.of(0, 10))

        assertThat(result.map { it.name })
            .containsExactly("종료일 없음 오늘 행사", "진행 중", "트리", "내일 시작", "14일 뒤 시작", "미정", "종료일 없는 지난 트리")
    }

    @Test
    fun `꽃 종류를 주면 그 꽃 축제만 후보로 고른 뒤 상한을 적용한다`() {
        val today = LocalDate.of(2026, 4, 1)
        repository.saveAllAndFlush(
            listOf(
                festival("빛 축제", today, today.plusDays(1), theme = FestivalTheme.LIGHT),
                festival("매화 축제", today, today.plusDays(2), theme = FestivalTheme.FLOWER).apply { bloomCategory = BloomCategory.PLUM },
                festival("벚꽃 축제", today, today.plusDays(3), theme = FestivalTheme.FLOWER).apply { bloomCategory = BloomCategory.CHERRY },
            ),
        )

        val result = repository.findExploreCandidates(today, today.plusDays(14), BloomCategory.CHERRY, EXPOSURE, PageRequest.of(0, 1))

        assertThat(result.map { it.name }).containsExactly("벚꽃 축제")
    }

    @Test
    fun `탐색 후보 조회에 pageable 상한을 적용한다`() {
        val today = LocalDate.of(2026, 4, 1)
        repository.saveAllAndFlush(
            listOf(
                festival("셋째", LocalDate.of(2026, 3, 1), LocalDate.of(2026, 4, 3), theme = FestivalTheme.FLOWER),
                festival("첫째", LocalDate.of(2026, 3, 2), LocalDate.of(2026, 4, 1), theme = FestivalTheme.FLOWER),
                festival("둘째", LocalDate.of(2026, 3, 3), LocalDate.of(2026, 4, 2), theme = FestivalTheme.FLOWER),
            ),
        )

        val result = repository.findExploreCandidates(today, today.plusDays(14), null, EXPOSURE, PageRequest.of(0, 2))

        assertThat(result.map { it.name }).containsExactly("첫째", "둘째")
    }

    @Test
    fun `upsert는 정규화 날짜를 적재하고 같은 축제 재적재 시 종료일을 갱신한다`() {
        repository.upsert(
            command(
                startsOn = LocalDate.of(2026, 5, 1),
                endsOn = LocalDate.of(2026, 5, 5),
            ),
        )
        entityManager.flush()
        entityManager.clear()

        val inserted = repository.findByNameAndVenueAndStartDate(NAME, VENUE, START_DATE)
        assertThat(inserted?.startsOn).isEqualTo(LocalDate.of(2026, 5, 1))
        assertThat(inserted?.endsOn).isEqualTo(LocalDate.of(2026, 5, 5))

        repository.upsert(
            command(
                startsOn = LocalDate.of(2026, 5, 1),
                endsOn = LocalDate.of(2026, 5, 7),
            ),
        )
        entityManager.flush()
        entityManager.clear()

        val updated = repository.findByNameAndVenueAndStartDate(NAME, VENUE, START_DATE)
        assertThat(updated?.startsOn).isEqualTo(LocalDate.of(2026, 5, 1))
        assertThat(updated?.endsOn).isEqualTo(LocalDate.of(2026, 5, 7))
    }

    @Test
    fun `upsert는 탐색 묶음과 꽃 종류를 저장하고 이름 분류가 바뀌면 고친다`() {
        repository.upsert(command(startsOn = LocalDate.of(2026, 5, 1), endsOn = LocalDate.of(2026, 5, 5)).copy(theme = "LIGHT"))
        entityManager.flush()
        entityManager.clear()
        assertThat(repository.findByNameAndVenueAndStartDate(NAME, VENUE, START_DATE)?.theme).isEqualTo(FestivalTheme.LIGHT)

        val written = repository.upsert(
            command(startsOn = LocalDate.of(2026, 5, 1), endsOn = LocalDate.of(2026, 5, 5))
                .copy(theme = "FLOWER", bloomCategory = "CHERRY"),
        )
        entityManager.flush()
        entityManager.clear()

        val updated = repository.findByNameAndVenueAndStartDate(NAME, VENUE, START_DATE)
        assertThat(written).isEqualTo(1)
        assertThat(updated?.theme).isEqualTo(FestivalTheme.FLOWER)
        assertThat(updated?.bloomCategory).isEqualTo(BloomCategory.CHERRY)
    }

    @Test
    fun `upsert는 회차 묶음이 없을 때만 채우고 이미 있으면 유지한다`() {
        val first = seriesRepository.saveAndFlush(FestivalSeries("GYEONGNAM:진해군항제"))
        val second = seriesRepository.saveAndFlush(FestivalSeries("GYEONGNAM:다른축제"))
        val base = command(startsOn = LocalDate.of(2026, 5, 1), endsOn = LocalDate.of(2026, 5, 5))
        repository.upsert(base)
        repository.upsert(base.copy(seriesId = first.id))
        entityManager.flush()
        entityManager.clear()
        assertThat(repository.findByNameAndVenueAndStartDate(NAME, VENUE, START_DATE)?.seriesId).isEqualTo(first.id)

        val written = repository.upsert(base.copy(seriesId = second.id))
        entityManager.flush()
        entityManager.clear()

        assertThat(written).isZero()
        assertThat(repository.findByNameAndVenueAndStartDate(NAME, VENUE, START_DATE)?.seriesId).isEqualTo(first.id)
    }

    @Test
    fun `지난 축제 조회는 확정된 탐색 축제를 종료일 범위로 최근 끝난 순으로 주고 연도와 달을 최근 순으로 준다`() {
        repository.saveAllAndFlush(
            listOf(
                festival("11월 말 종료", LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 28), theme = FestivalTheme.LIGHT),
                festival("10월에 시작해 11월 종료", LocalDate.of(2026, 10, 28), LocalDate.of(2026, 11, 3), theme = FestivalTheme.FLOWER),
                festival("종료일 없는 하루 행사", LocalDate.of(2026, 10, 10), null, theme = FestivalTheme.SUNRISE),
                festival("작년 12월 종료", LocalDate.of(2025, 12, 20), LocalDate.of(2025, 12, 25), theme = FestivalTheme.TREE),
                festival("묶음 없음", LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2)),
                festival("날짜 미정", LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2), theme = FestivalTheme.SNOW)
                    .apply { isDateConfirmed = false },
                festival("범위 밖", LocalDate.of(2025, 12, 1), LocalDate.of(2025, 12, 9), theme = FestivalTheme.SNOW),
                festival("시작일 없음", null, LocalDate.of(2026, 9, 5), theme = FestivalTheme.LIGHT),
                festival("임시 저장 트리", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 5), FestivalKind.TREE, FestivalTheme.TREE),
                festival("종료일 없는 트리", LocalDate.of(2026, 8, 1), null, FestivalKind.TREE, FestivalTheme.TREE),
                festival("공개 일출", LocalDate.of(2026, 7, 1), null, FestivalKind.SUNRISE, FestivalTheme.SUNRISE),
            ),
        )
        publish("종료일 없는 트리", "공개 일출")
        draft("11월 말 종료")
        val from = LocalDate.of(2025, 12, 10)
        val to = LocalDate.of(2026, 12, 9)

        val years = repository.findExploreEndedYears(from, to, EXPOSURE)
        val months = repository.findExploreEndedMonths(LocalDate.of(2026, 1, 1), to, EXPOSURE)
        val november = repository.findExploreEnded(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), EXPOSURE, PageRequest.of(0, 1))

        assertThat(years).containsExactly(2026, 2025)
        assertThat(months).containsExactly(11, 10)
        assertThat(november.totalElements).isEqualTo(2)
        assertThat(november.content.map { it.name }).containsExactly("11월 말 종료")
        assertThat(repository.findExploreEnded(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31), EXPOSURE, PageRequest.of(0, 10)).content.map { it.name })
            .containsExactly("종료일 없는 하루 행사")
    }

    @Test
    fun `upsert는 같은 키의 직접 등록 행을 덮어쓰지 않는다`() {
        repository.saveAndFlush(
            Festival(
                name = NAME,
                venue = VENUE,
                startDate = START_DATE,
                endDate = "2026-05-03",
                startsOn = LocalDate.of(2026, 5, 1),
                endsOn = LocalDate.of(2026, 5, 3),
                source = FestivalSource.MANUAL,
            ),
        )
        entityManager.clear()

        val written = repository.upsert(command(startsOn = LocalDate.of(2026, 5, 1), endsOn = LocalDate.of(2026, 5, 9)))
        entityManager.flush()
        entityManager.clear()

        val manual = repository.findByNameAndVenueAndStartDate(NAME, VENUE, START_DATE)
        assertThat(written).isZero()
        assertThat(manual?.source).isEqualTo(FestivalSource.MANUAL)
        assertThat(manual?.endsOn).isEqualTo(LocalDate.of(2026, 5, 3))
    }

    @Test
    fun `upsert로 들어온 행은 공공데이터 출처의 축제 종류다`() {
        repository.upsert(command(startsOn = LocalDate.of(2026, 5, 1), endsOn = LocalDate.of(2026, 5, 5)))
        entityManager.flush()
        entityManager.clear()

        val inserted = repository.findByNameAndVenueAndStartDate(NAME, VENUE, START_DATE)
        assertThat(inserted?.source).isEqualTo(FestivalSource.PUBLIC_DATA)
        assertThat(inserted?.kind).isEqualTo(FestivalKind.FESTIVAL)
    }

    @Test
    fun `upsert는 원천 값이 그대로인 재적재에서 행을 쓰지 않는다`() {
        val first = command(startsOn = LocalDate.of(2026, 5, 1), endsOn = LocalDate.of(2026, 5, 5))

        assertThat(repository.upsert(first)).isEqualTo(1)
        assertThat(repository.upsert(first)).isZero()
        assertThat(repository.upsert(first.copy(endDate = null, endsOn = null))).isZero()
        assertThat(repository.upsert(first.copy(homepageUrl = "https://festival.example"))).isEqualTo(1)
    }

    @Test
    fun `sitemap 용 조회는 축제 전체와 공개한 명소의 id와 수정 시각을 id 오름차순으로 돌려준다`() {
        val saved = repository.saveAllAndFlush(
            listOf(
                festival("첫째", LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 2)),
                festival("정규화 실패", null, null),
                festival("크리스마스 트리", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), FestivalKind.TREE),
            ),
        )
        publish("크리스마스 트리")
        draft("첫째")
        repository.saveAndFlush(festival("임시 저장 일출", LocalDate.of(2026, 12, 1), null, FestivalKind.SUNRISE))

        val rows = repository.findExposedLastModified(EXPOSURE)

        assertThat(rows.map { it.id }).containsExactlyElementsOf(saved.map { requireNotNull(it.id) }.sorted())
        assertThat(rows.map { it.updatedAt }).doesNotContainNull()
    }

    @Test
    fun `좌표 범위 조회는 기간이 겹치는 축제와 공개한 트리 명소를 모두 돌려준다`() {
        repository.saveAllAndFlush(
            listOf(
                festival("봄꽃 축제", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5)).placedAt(35.15, 128.66),
                festival("크리스마스 트리", LocalDate.of(2026, 11, 20), LocalDate.of(2026, 12, 31), FestivalKind.TREE)
                    .placedAt(35.16, 128.66),
                festival("범위 밖 트리", LocalDate.of(2026, 11, 20), LocalDate.of(2026, 12, 31), FestivalKind.TREE)
                    .placedAt(36.50, 128.66),
                festival("기간 밖 축제", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 3)).placedAt(35.15, 128.66),
                festival("종료일 없는 트리", LocalDate.of(2026, 11, 1), null, FestivalKind.TREE).placedAt(35.16, 128.66),
                festival("임시 저장 트리", LocalDate.of(2026, 11, 20), LocalDate.of(2026, 12, 31), FestivalKind.TREE)
                    .placedAt(35.16, 128.66),
            ),
        )
        publish("크리스마스 트리", "범위 밖 트리", "종료일 없는 트리")
        draft("봄꽃 축제")

        val result = repository.findInBoundingBoxOverlapping(
            minLat = 35.0,
            maxLat = 35.3,
            minLng = 128.5,
            maxLng = 128.8,
            from = LocalDate.of(2026, 12, 1),
            to = LocalDate.of(2026, 12, 14),
            exposure = EXPOSURE,
        )

        assertThat(result.map { it.name }).containsExactlyInAnyOrder("봄꽃 축제", "크리스마스 트리", "종료일 없는 트리")
    }

    @Test
    fun `홍보 명소 조회는 시작 전과 종료 당일을 포함하고 종류 좌표 영역 종료 기준으로 제한하되 일출은 기간과 관계없이 넣는다`() {
        val today = LocalDate.of(2026, 11, 25)
        fun placed(name: String, start: LocalDate?, end: LocalDate?, kind: FestivalKind = FestivalKind.TREE) =
            festival(name, start, end, kind).placedAt(35.15, 128.66)
        val included = listOf(
            placed("시작 전 트리", today.plusDays(10), today.plusDays(30)),
            placed("진행 중 트리", today.minusDays(10), today.plusDays(10)),
            placed("종료 당일 일출", today.minusDays(10), today, FestivalKind.SUNRISE),
            placed("종료일 없는 오늘 트리", today, null),
            placed("종료일 없는 지난 트리", today.minusDays(1), null),
            placed("종료일 없는 예정 일출", today.plusDays(10), null, FestivalKind.SUNRISE),
            placed("종료한 일출", today.minusDays(10), today.minusDays(1), FestivalKind.SUNRISE),
            placed("종료일 없는 지난 일출", today.minusDays(30), null, FestivalKind.SUNRISE),
            placed("남서 경계", today, today).placedAt(35.0, 128.5),
            placed("북동 경계", today, today).placedAt(35.3, 128.8),
        )
        val excluded = listOf(
            placed("종료한 트리", today.minusDays(10), today.minusDays(1)),
            placed("일반 축제", today, today, FestivalKind.FESTIVAL),
            placed("날짜 미상", null, null),
            placed("남쪽 밖", today, today).placedAt(34.999, 128.66),
            placed("북쪽 밖", today, today).placedAt(35.301, 128.66),
            placed("서쪽 밖", today, today).placedAt(35.15, 128.499),
            placed("동쪽 밖", today, today).placedAt(35.15, 128.801),
            placed("위도 없음", today, today).apply { latitude = null },
            placed("경도 없음", today, today).apply { longitude = null },
        )
        val hidden = listOf(
            placed("임시 저장 트리", today, today.plusDays(1)),
            placed("임시 저장 일출", today, null, FestivalKind.SUNRISE),
        )
        repository.saveAllAndFlush(included + excluded + hidden)
        (included + excluded).forEach { saveEditorial(it, FestivalEditorialStatus.PUBLISHED) }
        hidden.forEach { saveEditorial(it, FestivalEditorialStatus.DRAFT) }
        entityManager.flush()
        entityManager.clear()

        val result = repository.findInBoundingBoxEndingOnOrAfter(
            kinds = listOf(FestivalKind.TREE, FestivalKind.SUNRISE),
            minLat = 35.0, maxLat = 35.3, minLng = 128.5, maxLng = 128.8,
            from = today,
            openEndedKinds = listOf(FestivalKind.SUNRISE),
            exposure = EXPOSURE,
        )

        assertThat(result.map { it.name }).containsExactlyElementsOf(included.map { it.name })
    }

    @Test
    fun `좌표 있는 일출 명소 조회는 공개한 명소만 돌려준다`() {
        val day = LocalDate.of(2026, 12, 1)
        repository.saveAllAndFlush(
            listOf(
                festival("공개 일출", day, null, FestivalKind.SUNRISE).placedAt(35.15, 128.66),
                festival("좌표 없는 일출", day, null, FestivalKind.SUNRISE),
                festival("에디토리얼 없는 일출", day, null, FestivalKind.SUNRISE).placedAt(35.15, 128.66),
                festival("공개 트리", day, null, FestivalKind.TREE).placedAt(35.15, 128.66),
            ),
        )
        publish("공개 일출", "좌표 없는 일출", "공개 트리")

        assertThat(repository.findExposedWithCoordinates(FestivalKind.SUNRISE, EXPOSURE).map { it.name })
            .containsExactly("공개 일출")
    }

    private fun publish(vararg names: String) {
        repository.findAll().filter { it.name in names }.forEach { saveEditorial(it, FestivalEditorialStatus.PUBLISHED) }
    }

    private fun draft(name: String) {
        saveEditorial(repository.findAll().single { it.name == name }, FestivalEditorialStatus.DRAFT)
    }

    private fun saveEditorial(festival: Festival, status: FestivalEditorialStatus) {
        editorialRepository.saveAndFlush(FestivalEditorial(festivalId = requireNotNull(festival.id), status = status))
    }

    private fun Festival.placedAt(lat: Double, lng: Double): Festival = apply {
        latitude = lat
        longitude = lng
    }

    private fun festival(
        name: String,
        startsOn: LocalDate?,
        endsOn: LocalDate?,
        kind: FestivalKind = FestivalKind.FESTIVAL,
        theme: FestivalTheme? = null,
    ): Festival = Festival(
        name = name,
        venue = "$name 장소",
        startDate = startsOn?.toString() ?: "파싱불가",
        endDate = endsOn?.toString(),
        startsOn = startsOn,
        endsOn = endsOn,
        kind = kind,
        theme = theme,
    )

    private fun command(startsOn: LocalDate, endsOn: LocalDate): FestivalUpsertCommand = FestivalUpsertCommand(
        name = NAME,
        venue = VENUE,
        startDate = START_DATE,
        endDate = endsOn.toString(),
        startsOn = startsOn,
        endsOn = endsOn,
        hostOrganization = null,
        organizingInstitution = null,
        supportingInstitution = null,
        phoneNumber = null,
        homepageUrl = null,
        roadAddress = null,
        landLotAddress = null,
        latitude = null,
        longitude = null,
        referenceDate = null,
        providerInstitutionCode = null,
        providerInstitutionName = null,
        theme = null,
        bloomCategory = null,
    )

    companion object {
        private const val NAME = "봄꽃 축제"
        private const val VENUE = "중앙광장"
        private const val START_DATE = "2026-05-01"
        private val EXPOSURE = FestivalExposure.PUBLIC
    }
}
