package com.peakda.server.domain.seasonal.application

import com.peakda.server.domain.seasonal.entity.BloomCategory
import com.peakda.server.domain.seasonal.entity.BloomStatus
import com.peakda.server.domain.spot.entity.BloomStage
import com.peakda.server.domain.spot.entity.Plant
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.entity.SpotRecord
import com.peakda.server.domain.spot.entity.SpotRecordPlant
import com.peakda.server.domain.spot.entity.SpotRecordPlantId
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.repository.PlantRepository
import com.peakda.server.domain.spot.repository.SpotRecordPlantRepository
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import org.springframework.test.util.ReflectionTestUtils
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class LocalSpotBloomResolverTest {

    private val spotRecordPlantRepository = mock(SpotRecordPlantRepository::class.java)
    private val plantRepository = mock(PlantRepository::class.java)

    private val spotRecordRepository = mock(SpotRecordRepository::class.java)

    private val resolver = LocalSpotBloomResolver(
        spotRecordRepository,
        spotRecordPlantRepository,
        plantRepository,
        LocalSpotBloomProperties(),
        Clock.fixed(TODAY.atStartOfDay(KST).toInstant(), KST),
    )

    @Test
    fun `카테고리별로 가장 최근 기록의 단계를 상태로 환산한다`() {
        val older = record(1L, visitedDate = LocalDate.of(2026, 3, 20), stage = BloomStage.EARLY)
        val newer = record(2L, visitedDate = LocalDate.of(2026, 4, 1), stage = BloomStage.STARTING)
        stubCherry(older, newer)

        val signals = resolver.resolve(listOf(SPOT_ID))

        assertThat(signals).containsOnlyKeys(SPOT_ID)
        assertThat(signals.getValue(SPOT_ID))
            .containsExactly(LocalBloomSignal(BloomCategory.CHERRY, BloomStatus.STARTED))
    }

    @Test
    fun `최신 기록이 LATE 면 과거 절정 기록으로 되돌아가지 않고 늦었다로 남는다`() {
        val peak = record(1L, visitedDate = LocalDate.of(2026, 4, 1), stage = BloomStage.PEAK)
        val late = record(2L, visitedDate = LocalDate.of(2026, 4, 9), stage = BloomStage.LATE)
        stubCherry(peak, late)

        val signals = resolver.resolve(listOf(SPOT_ID))

        assertThat(signals.getValue(SPOT_ID))
            .containsExactly(LocalBloomSignal(BloomCategory.CHERRY, BloomStatus.ENDED))
    }

    @Test
    fun `방문일이 같으면 나중에 작성한 기록이 이긴다`() {
        val sameDay = LocalDate.of(2026, 4, 1)
        val first = record(
            id = 1L,
            visitedDate = sameDay,
            stage = BloomStage.PEAK,
            createdAt = Instant.parse("2026-04-01T01:00:00Z"),
        )
        val second = record(
            id = 2L,
            visitedDate = sameDay,
            stage = BloomStage.EARLY,
            createdAt = Instant.parse("2026-04-01T09:00:00Z"),
        )
        stubCherry(first, second)

        // 레포지토리는 정렬을 보장하지 않으므로 오래된 기록이 먼저 오는 순서로 돌려준다.
        val signals = resolver.resolve(listOf(SPOT_ID))

        assertThat(signals.getValue(SPOT_ID))
            .containsExactly(LocalBloomSignal(BloomCategory.CHERRY, BloomStatus.PREPARING))
    }

    @Test
    fun `카테고리를 알 수 없는 식물만 달린 기록은 신호를 만들지 않는다`() {
        val untagged = record(1L, visitedDate = LocalDate.of(2026, 4, 1), stage = BloomStage.PEAK)
        stubObservations(untagged)
        `when`(spotRecordPlantRepository.findByIdSpotRecordIdIn(listOf(1L)))
            .thenReturn(listOf(SpotRecordPlant(SpotRecordPlantId(1L, PLANT_ID))))
        `when`(plantRepository.findAllById(setOf(PLANT_ID)))
            .thenReturn(listOf(plant(PLANT_ID, category = null)))

        assertThat(resolver.resolve(listOf(SPOT_ID))).isEmpty()
    }

    @Test
    fun `오늘 KST 기준 30일 전부터의 관측만 조회하고 방문일 없는 기록은 그날 UTC 자정부터 작성된 것만 조회한다`() {
        resolver.resolve(listOf(SPOT_ID))

        // 2026-04-10 기준 30일 전(경계 포함)은 3/11. 방문일이 없으면 작성 시각의 UTC 날짜가 관측일이다.
        verify(spotRecordRepository).findBloomObservationsSince(
            listOf(SPOT_ID),
            SpotRecordStatus.PUBLISHED,
            LocalDate.of(2026, 3, 11),
            Instant.parse("2026-03-11T00:00:00Z"),
        )
    }

    @Test
    fun `방문일이 없는 기록은 작성 시각의 UTC 날짜를 관측일로 비교한다`() {
        // KST 로는 4/6 이지만 UTC 로는 4/5 에 작성된 기록 — 4/6 방문 기록보다 오래된 관측이다.
        val noVisit = record(1L, visitedDate = null, stage = BloomStage.PEAK, createdAt = Instant.parse("2026-04-05T20:00:00Z"))
        val visited = record(2L, visitedDate = LocalDate.of(2026, 4, 6), stage = BloomStage.EARLY, createdAt = Instant.parse("2026-04-05T10:00:00Z"))
        stubCherry(noVisit, visited)

        assertThat(resolver.resolve(listOf(SPOT_ID)).getValue(SPOT_ID))
            .containsExactly(LocalBloomSignal(BloomCategory.CHERRY, BloomStatus.PREPARING))
    }

    @Test
    fun `스팟이 없거나 유효 기간이 음수면 기록을 조회하지 않는다`() {
        assertThat(resolver.resolve(emptyList())).isEmpty()
        val disabled = LocalSpotBloomResolver(
            spotRecordRepository,
            spotRecordPlantRepository,
            plantRepository,
            LocalSpotBloomProperties(maxAgeDays = -1),
            Clock.fixed(TODAY.atStartOfDay(KST).toInstant(), KST),
        )
        assertThat(disabled.resolve(listOf(SPOT_ID))).isEmpty()

        verifyNoInteractions(spotRecordRepository, spotRecordPlantRepository, plantRepository)
    }

    /** 리졸버가 TODAY 기준 유효 기간으로 조회했을 때 [records] 가 돌아오게 한다. */
    private fun stubObservations(vararg records: SpotRecord) {
        `when`(
            spotRecordRepository.findBloomObservationsSince(
                listOf(SPOT_ID),
                SpotRecordStatus.PUBLISHED,
                OBSERVED_FROM,
                OBSERVED_FROM.atStartOfDay(ZoneOffset.UTC).toInstant(),
            ),
        ).thenReturn(records.toList())
    }

    private fun stubCherry(vararg records: SpotRecord) {
        stubObservations(*records)
        `when`(spotRecordPlantRepository.findByIdSpotRecordIdIn(records.map { requireNotNull(it.id) }))
            .thenReturn(records.map { SpotRecordPlant(SpotRecordPlantId(requireNotNull(it.id), PLANT_ID)) })
        `when`(plantRepository.findAllById(setOf(PLANT_ID)))
            .thenReturn(listOf(plant(PLANT_ID, BloomCategory.CHERRY)))
    }

    private fun record(
        id: Long,
        visitedDate: LocalDate?,
        stage: BloomStage,
        createdAt: Instant = Instant.parse("2026-04-01T00:00:00Z"),
    ): SpotRecord {
        val record = SpotRecord(
            spotId = SPOT_ID,
            userId = 7L,
            visitedDate = visitedDate,
            bloomStage = stage,
            status = SpotRecordStatus.PUBLISHED,
        )
        ReflectionTestUtils.setField(record, "id", id)
        ReflectionTestUtils.setField(record, "createdAt", createdAt)
        return record
    }

    private fun plant(id: Long, category: BloomCategory?): Plant {
        val plant = Plant(name = "p-$id", status = PlantStatus.ACTIVE, bloomCategory = category)
        ReflectionTestUtils.setField(plant, "id", id)
        return plant
    }

    companion object {
        private val KST: ZoneId = ZoneId.of("Asia/Seoul")
        private val TODAY: LocalDate = LocalDate.of(2026, 4, 10)
        private val OBSERVED_FROM: LocalDate = TODAY.minusDays(30)
        private const val SPOT_ID = 100L
        private const val PLANT_ID = 10L
    }
}
