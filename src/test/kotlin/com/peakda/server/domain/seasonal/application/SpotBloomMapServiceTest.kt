package com.peakda.server.domain.seasonal.application

import com.peakda.server.domain.attraction.application.AttractionEligibilityProperties
import com.peakda.server.domain.attraction.entity.Attraction
import com.peakda.server.domain.attraction.repository.AttractionRepository
import com.peakda.server.domain.festival.application.FestivalExposure
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.repository.FestivalRepository
import com.peakda.server.domain.seasonal.entity.BloomCategory
import com.peakda.server.domain.seasonal.entity.BloomStatus
import com.peakda.server.domain.seasonal.entity.Estimator
import com.peakda.server.domain.seasonal.entity.Region
import com.peakda.server.domain.seasonal.entity.SeasonalBloomEstimate
import com.peakda.server.domain.seasonal.repository.SeasonalBloomEstimateRepository
import com.peakda.server.domain.spot.application.NorthPortPinProperties
import com.peakda.server.domain.spot.application.NorthPortPinService
import com.peakda.server.domain.spot.entity.BloomStage
import com.peakda.server.domain.spot.entity.Plant
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotRecord
import com.peakda.server.domain.spot.entity.SpotRecordPlant
import com.peakda.server.domain.spot.entity.SpotRecordPlantId
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.repository.PlantRepository
import com.peakda.server.domain.spot.repository.SpotRecordPlantRepository
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import com.peakda.server.domain.spot.repository.SpotRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.test.util.ReflectionTestUtils
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class SpotBloomMapServiceTest {

    private val festivalRepository = mock(FestivalRepository::class.java)
    private val attractionRepository = mock(AttractionRepository::class.java)
    private val seasonalBloomEstimateRepository = mock(SeasonalBloomEstimateRepository::class.java)
    private val bloomBaseDateResolver = mock(BloomBaseDateResolver::class.java)
    private val spotRepository = mock(SpotRepository::class.java)
    private val spotRecordRepository = mock(SpotRecordRepository::class.java)
    private val spotRecordPlantRepository = mock(SpotRecordPlantRepository::class.java)
    private val plantRepository = mock(PlantRepository::class.java)

    private val localSpotBloomResolver = LocalSpotBloomResolver(
        spotRecordRepository,
        spotRecordPlantRepository,
        plantRepository,
        LocalSpotBloomProperties(),
        Clock.fixed(LocalDate.of(2026, 4, 2).atStartOfDay(KST).toInstant(), KST),
    )

    private val service = createService()

    private fun createService(
        northPortPinService: NorthPortPinService = NorthPortPinService(NorthPortPinProperties()),
    ) = SpotBloomMapService(
        attractionRepository,
        seasonalBloomEstimateRepository,
        bloomBaseDateResolver,
        BloomStatusWindowResolver(BloomStatusWindowProperties()),
        spotRepository,
        localSpotBloomResolver,
        AttractionEligibilityProperties(setOf("12")),
        northPortPinService,
        festivalRepository,
        Clock.fixed(LocalDate.of(2026, 11, 25).atStartOfDay(KST).toInstant(), KST),
    )

    private val baseDate = LocalDate.of(2026, 3, 30)

    @Test
    fun `명소형 핀은 추정을 상속하고 기존 Spot 행이 있으면 spotId 를 채우며 늦었다 슬롯도 노출한다`() {
        stubAttractions(attraction(ATTRACTION_ID, "남산"))
        stubAttractionEstimates(
            estimate(BloomCategory.CHERRY, BloomStatus.PEAK, confidence = 0.9),
            estimate(BloomCategory.AZALEA, BloomStatus.ENDED, confidence = 0.8),
        )
        stubMaterializedSpot(spotId = 100L)
        stubNoLocalSpots()

        val response = service.map(MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG, category = null, date = null)

        assertThat(response.baseDate).isEqualTo(baseDate)
        assertThat(response.pins).hasSize(1)
        val pin = response.pins.first()
        assertThat(pin.spotId).isEqualTo(100L)
        assertThat(pin.attractionId).isEqualTo(ATTRACTION_ID)
        assertThat(pin.type).isEqualTo(SpotType.ATTRACTION)
        assertThat(pin.blooms).extracting<BloomCategory> { it.category }
            .containsExactly(BloomCategory.CHERRY, BloomCategory.AZALEA)
    }

    @Test
    fun `명소형 핀은 materialize 된 Spot 행이 없으면 spotId 가 null 이다`() {
        stubAttractions(attraction(ATTRACTION_ID, "남산"))
        stubAttractionEstimates(estimate(BloomCategory.CHERRY, BloomStatus.STARTED, confidence = 0.7))
        `when`(spotRepository.findByTypeAndAttractionIdIn(SpotType.ATTRACTION, listOf(ATTRACTION_ID)))
            .thenReturn(emptyList())
        stubNoLocalSpots()

        val response = service.map(MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG, category = null, date = null)

        assertThat(response.pins).hasSize(1)
        assertThat(response.pins.first().spotId).isNull()
        assertThat(response.pins.first().attractionId).isEqualTo(ATTRACTION_ID)
    }

    @Test
    fun `동네형 핀은 최근 기록의 단계를 상태로 환산하고 LATE 는 늦었다로 남긴다`() {
        stubNoAttractions()
        val spot = localSpot(SPOT_ID, "벚꽃길")
        `when`(spotRepository.findVisibleInBoundingBox(SpotType.LOCAL, MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG))
            .thenReturn(listOf(spot))

        // CHERRY: 최근(rec1 PEAK) 이 과거(rec2 EARLY) 보다 우선. CAMELLIA: 유일 기록이 LATE → 늦었다.
        val rec1 = record(1L, SPOT_ID, LocalDate.of(2026, 4, 1), BloomStage.PEAK)
        val rec2 = record(2L, SPOT_ID, LocalDate.of(2026, 3, 20), BloomStage.EARLY)
        val rec3 = record(3L, SPOT_ID, LocalDate.of(2026, 4, 2), BloomStage.LATE)
        `when`(spotRecordRepository.findBloomObservationsSince(listOf(SPOT_ID), SpotRecordStatus.PUBLISHED, OBSERVED_FROM, CREATED_FROM))
            .thenReturn(listOf(rec1, rec2, rec3))

        val cherry = plant(10L, BloomCategory.CHERRY)
        val camellia = plant(11L, BloomCategory.CAMELLIA)
        `when`(spotRecordPlantRepository.findByIdSpotRecordIdIn(listOf(1L, 2L, 3L))).thenReturn(
            listOf(
                SpotRecordPlant(SpotRecordPlantId(1L, 10L)),
                SpotRecordPlant(SpotRecordPlantId(2L, 10L)),
                SpotRecordPlant(SpotRecordPlantId(3L, 11L)),
            ),
        )
        `when`(plantRepository.findAllById(setOf(10L, 11L))).thenReturn(listOf(cherry, camellia))

        val response = service.map(MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG, category = null, date = null)

        assertThat(response.pins).hasSize(1)
        val pin = response.pins.first()
        assertThat(pin.spotId).isEqualTo(SPOT_ID)
        assertThat(pin.type).isEqualTo(SpotType.LOCAL)
        assertThat(pin.attractionId).isNull()
        // 신호는 기록이 최근일수록 앞이다 — rec3(4/2 CAMELLIA) 다음 rec1(4/1 CHERRY).
        assertThat(pin.blooms.map { it.category })
            .containsExactly(BloomCategory.CAMELLIA, BloomCategory.CHERRY)
        assertThat(pin.blooms.map { it.status })
            .containsExactly(BloomStatus.ENDED, BloomStatus.PEAK)
    }

    @Test
    fun `동네 핀은 방문 후 30일까지 표시하고 오래되거나 상태 없는 기록은 제외한다`() {
        stubNoAttractions()
        val spots = (0L..4L).map { localSpot(SPOT_ID + it, "동네 스팟 $it") }
        `when`(spotRepository.findVisibleInBoundingBox(SpotType.LOCAL, MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG))
            .thenReturn(spots)
        // 31일 경과한 3/2 기록은 조회 조건(관측일 3/3 이후)에서 빠진다. 경계 자체는 LocalBloomSignalQueryTest 가 DB 로 확인한다.
        val records = listOf(
            record(2L, SPOT_ID + 1, LocalDate.of(2026, 3, 3), BloomStage.PEAK), // 30일 경과
            record(3L, SPOT_ID + 2, LocalDate.of(2026, 3, 4), BloomStage.STARTING), // 29일 경과
            record(4L, SPOT_ID + 3, LocalDate.of(2026, 4, 1), BloomStage.PEAK), // 카테고리 없음
        )
        `when`(
            spotRecordRepository.findBloomObservationsSince(
                spots.map { requireNotNull(it.id) },
                SpotRecordStatus.PUBLISHED,
                OBSERVED_FROM,
                CREATED_FROM,
            ),
        ).thenReturn(records)
        `when`(spotRecordPlantRepository.findByIdSpotRecordIdIn(listOf(2L, 3L, 4L))).thenReturn(
            listOf(
                SpotRecordPlant(SpotRecordPlantId(2L, 10L)),
                SpotRecordPlant(SpotRecordPlantId(3L, 10L)),
                SpotRecordPlant(SpotRecordPlantId(4L, 11L)),
            ),
        )
        val untagged = Plant(name = "장미", status = PlantStatus.ACTIVE).also {
            ReflectionTestUtils.setField(it, "id", 11L)
        }
        `when`(plantRepository.findAllById(setOf(10L, 11L)))
            .thenReturn(listOf(plant(10L, BloomCategory.CHERRY), untagged))

        val response = service.map(MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG, category = null, date = null)

        assertThat(response.count).isEqualTo(2)
        assertThat(response.pins.map { it.spotId }).containsExactly(SPOT_ID + 1, SPOT_ID + 2)
        assertThat(response.pins).allSatisfy { pin ->
            assertThat(pin.type).isEqualTo(SpotType.LOCAL)
            assertThat(pin.blooms).isNotEmpty()
        }
        assertThat(response.pins.map { it.blooms.single().status })
            .containsExactly(BloomStatus.PEAK, BloomStatus.STARTED)
    }

    @Test
    fun `방문예정일이 주어지면 명소형 상태를 절정 구간 기준으로 재계산한다`() {
        stubAttractions(attraction(ATTRACTION_ID, "여좌천"))
        // 저장 상태는 PREPARING 이지만 방문예정일이 절정 구간 안이면 PEAK 로 재계산된다.
        stubAttractionEstimates(
            estimate(
                BloomCategory.CHERRY,
                BloomStatus.PREPARING,
                confidence = 0.8,
                peakStart = LocalDate.of(2026, 4, 1),
                peakEnd = LocalDate.of(2026, 4, 10),
            ),
        )
        stubMaterializedSpot(spotId = 100L)
        stubNoLocalSpots()

        val response = service.map(
            MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG,
            category = null,
            date = LocalDate.of(2026, 4, 5),
        )

        assertThat(response.pins.first().blooms.first().status).isEqualTo(BloomStatus.PEAK)
    }

    @Test
    fun `방문예정일이 이르다 창보다 앞서면 개화전으로 재계산한다`() {
        stubAttractions(attraction(ATTRACTION_ID, "여좌천"))
        stubAttractionEstimates(
            estimate(
                BloomCategory.CHERRY,
                BloomStatus.PEAK,
                confidence = 0.8,
                peakStart = LocalDate.of(2026, 4, 1),
                peakEnd = LocalDate.of(2026, 4, 10),
            ),
        )
        stubMaterializedSpot(spotId = 100L)
        stubNoLocalSpots()

        val response = service.map(
            MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG,
            category = null,
            // 절정 15일 전은 "미리 계획 중"이라 부를 시기가 아니다.
            date = LocalDate.of(2026, 3, 17),
        )

        assertThat(response.pins.first().blooms.first().status).isEqualTo(BloomStatus.BEFORE_SEASON)
    }

    @Test
    fun `category 필터는 해당 카테고리 슬롯만 남긴다`() {
        stubAttractions(attraction(ATTRACTION_ID, "남산"))
        `when`(
            seasonalBloomEstimateRepository.findByBaseDateAndAttractionIdInAndBloomCategory(
                baseDate, listOf(ATTRACTION_ID), BloomCategory.CHERRY,
            ),
        ).thenReturn(listOf(estimate(BloomCategory.CHERRY, BloomStatus.PEAK, confidence = 0.9)))
        stubMaterializedSpot(spotId = 100L)
        stubNoLocalSpots()

        val response = service.map(MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG, category = BloomCategory.CHERRY, date = null)

        assertThat(response.pins.first().blooms).extracting<BloomCategory> { it.category }
            .containsExactly(BloomCategory.CHERRY)
    }

    @Test
    fun `categories 반복 파라미터는 레포지토리 IN 조회로 합집합 슬롯을 반환한다`() {
        stubAttractions(attraction(ATTRACTION_ID, "남산"))
        `when`(
            seasonalBloomEstimateRepository.findByBaseDateAndAttractionIdInAndBloomCategoryIn(
                baseDate,
                listOf(ATTRACTION_ID),
                listOf(BloomCategory.CHERRY, BloomCategory.AZALEA),
            ),
        ).thenReturn(
            listOf(
                estimate(BloomCategory.CHERRY, BloomStatus.PEAK, confidence = 0.9),
                estimate(BloomCategory.AZALEA, BloomStatus.STARTED, confidence = 0.8),
            ),
        )
        stubMaterializedSpot(spotId = 100L)
        stubNoLocalSpots()

        val response = service.map(
            MIN_LAT,
            MAX_LAT,
            MIN_LNG,
            MAX_LNG,
            categories = listOf(BloomCategory.CHERRY, BloomCategory.AZALEA),
            status = null,
            region = null,
            date = null,
        )

        assertThat(response.pins.single().blooms).extracting<BloomCategory> { it.category }
            .containsExactlyInAnyOrder(BloomCategory.CHERRY, BloomCategory.AZALEA)
    }

    @Test
    fun `status 필터는 명소 추정과 동네 관측에 동일한 BloomStatus를 적용한다`() {
        val attraction = attraction(ATTRACTION_ID, "남산").also { it.areaCode = "1" }
        stubAttractions(attraction)
        stubAttractionEstimates(estimate(BloomCategory.CHERRY, BloomStatus.PEAK, confidence = 0.9))
        stubMaterializedSpot(spotId = 100L)

        val local = localSpot(SPOT_ID, "벚꽃길").also { it.address = "서울특별시 중구" }
        `when`(spotRepository.findVisibleInBoundingBox(SpotType.LOCAL, MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG))
            .thenReturn(listOf(local))
        val record = record(1L, SPOT_ID, LocalDate.of(2026, 4, 1), BloomStage.PEAK)
        `when`(spotRecordRepository.findBloomObservationsSince(listOf(SPOT_ID), SpotRecordStatus.PUBLISHED, OBSERVED_FROM, CREATED_FROM))
            .thenReturn(listOf(record))
        `when`(spotRecordPlantRepository.findByIdSpotRecordIdIn(listOf(1L))).thenReturn(
            listOf(SpotRecordPlant(SpotRecordPlantId(1L, 10L))),
        )
        `when`(plantRepository.findAllById(setOf(10L))).thenReturn(listOf(plant(10L, BloomCategory.CHERRY)))

        val response = service.map(
            MIN_LAT,
            MAX_LAT,
            MIN_LNG,
            MAX_LNG,
            categories = null,
            status = BloomStatus.PEAK,
            region = Region.CAPITAL,
            date = null,
        )

        assertThat(response.pins).hasSize(2)
        assertThat(response.pins).allSatisfy { pin ->
            assertThat(pin.blooms).allMatch { it.status == BloomStatus.PEAK }
        }
    }

    @Test
    fun `권역 필터는 bbox 결과와 AND로 동작하고 LOCAL 판정 불가 주소는 제외한다`() {
        val attraction = attraction(ATTRACTION_ID, "세종 명소").also { it.areaCode = "8" }
        stubAttractions(attraction)
        stubAttractionEstimates(estimate(BloomCategory.CHERRY, BloomStatus.PEAK, confidence = 0.9))
        stubMaterializedSpot(spotId = 100L)

        val unknownLocal = localSpot(SPOT_ID, "주소 불명")
        `when`(spotRepository.findVisibleInBoundingBox(SpotType.LOCAL, MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG))
            .thenReturn(listOf(unknownLocal))

        val response = service.map(
            MIN_LAT,
            MAX_LAT,
            MIN_LNG,
            MAX_LNG,
            categories = null,
            status = null,
            region = Region.CHUNGCHEONG,
            date = null,
        )

        assertThat(response.pins).hasSize(1)
        assertThat(response.pins.single().attractionId).isEqualTo(ATTRACTION_ID)
    }

    // --- fixtures ---

    private fun stubAttractions(vararg attractions: Attraction) {
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(baseDate)
        `when`(attractionRepository.findVisibleInBoundingBoxByContentTypes(setOf("12"), emptySet(), MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG))
            .thenReturn(attractions.toList())
    }

    @Test
    fun `개화 데이터가 없어도 홍보 핀은 반환하며 기존 핀 수에는 포함하지 않는다`() {
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(null)
        stubNoLocalSpots()
        val response = serviceWithPromotion().map(MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG, category = null, date = null)

        assertThat(response.baseDate).isNull()
        assertThat(response.count).isZero()
        assertThat(response.pins).isEmpty()
        val pin = response.promotionalPins.single()
        assertThat(pin.id).isEqualTo("BUSAN_NORTH_PORT")
        assertThat(pin.iconKey).isEqualTo("SHARK")
        assertThat(pin.linkUrl).isEqualTo("https://example.com/north-port")
    }

    @Test
    fun `꽃 상태 방문예정일 필터를 적용해도 홍보 핀은 유지한다`() {
        stubNoAttractions()
        stubNoLocalSpots()
        val response = serviceWithPromotion().map(
            MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG,
            categories = listOf(BloomCategory.CHERRY),
            status = BloomStatus.PEAK,
            region = Region.GYEONGSANG,
            date = LocalDate.of(2026, 12, 3),
        )

        assertThat(response.promotionalPins).hasSize(1)
    }

    @Test
    fun `경상 외 권역에서는 북항 홍보 핀을 제외한다`() {
        stubNoAttractions()
        stubNoLocalSpots()
        val response = serviceWithPromotion().map(
            MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG,
            categories = null,
            status = null,
            region = Region.CAPITAL,
            date = null,
        )

        assertThat(response.promotionalPins).isEmpty()
    }

    @Test
    fun `트리와 일출 핀은 권역 꽃 상태 방문일 필터와 무관하게 한국 시간 오늘 기준으로 조회한다`() {
        stubNoAttractions()
        stubNoLocalSpots()
        stubFestivalPins()

        val response = serviceWithPromotion().map(
            MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG,
            categories = listOf(BloomCategory.CHERRY, BloomCategory.MAPLE),
            status = BloomStatus.PEAK,
            region = Region.CAPITAL,
            date = LocalDate.of(2030, 1, 1),
        )

        assertThat(response.promotionalPins.map { it.id }).containsExactly("TREE_201", "SUNRISE_202")
        assertThat(response.promotionalPins.map { it.iconKey }).containsExactly("TREE", "SUNRISE")
        assertThat(response.promotionalPins.map { it.linkUrl }).containsExactly("/festivals/201", "/festivals/202")
        assertThat(response.promotionalPins.map { it.name }).containsExactly("테스트 트리", "테스트 일출")
        assertThat(response.promotionalPins.map { it.latitude }).containsOnly(MIN_LAT)
        assertThat(response.promotionalPins.map { it.longitude }).containsOnly(MIN_LNG)
        assertThat(response.pins).isEmpty()
        assertThat(response.count).isZero()
        verify(festivalRepository).findInBoundingBoxEndingOnOrAfter(
            listOf(FestivalKind.TREE, FestivalKind.SUNRISE), MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG,
            LocalDate.of(2026, 11, 25), listOf(FestivalKind.SUNRISE), FestivalExposure.PUBLIC,
        )
    }

    @Test
    fun `개화 데이터가 없어도 북항 트리 일출 핀이 공존하며 count에 포함하지 않는다`() {
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(null)
        stubNoLocalSpots()
        stubFestivalPins()

        val response = serviceWithPromotion().map(MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG, category = null, date = null)

        assertThat(response.baseDate).isNull()
        assertThat(response.promotionalPins.map { it.id })
            .containsExactly("BUSAN_NORTH_PORT", "TREE_201", "SUNRISE_202")
        assertThat(response.pins).isEmpty()
        assertThat(response.count).isZero()
    }

    @Test
    fun `개화 핀 count는 트리 일출 핀 수와 독립적이다`() {
        stubAttractions(attraction(ATTRACTION_ID, "남산"))
        stubAttractionEstimates(estimate(BloomCategory.CHERRY, BloomStatus.PEAK, confidence = 0.9))
        stubMaterializedSpot(spotId = 100L)
        stubNoLocalSpots()
        stubFestivalPins()

        val response = serviceWithPromotion().map(MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG, category = null, date = null)

        assertThat(response.pins).hasSize(1)
        assertThat(response.count).isEqualTo(1)
        assertThat(response.promotionalPins).hasSize(3)
    }

    private fun stubFestivalPins() {
        val festivals = listOf(FestivalKind.TREE, FestivalKind.SUNRISE).mapIndexed { index, kind ->
            Festival(
                name = if (kind == FestivalKind.TREE) "테스트 트리" else "테스트 일출",
                venue = "테스트 장소",
                startDate = "2026-12-01",
                startsOn = LocalDate.of(2026, 12, 1),
                endsOn = LocalDate.of(2027, 1, 1),
                latitude = MIN_LAT,
                longitude = MIN_LNG,
                kind = kind,
            ).also { ReflectionTestUtils.setField(it, "id", 201L + index) }
        }
        `when`(festivalRepository.findInBoundingBoxEndingOnOrAfter(
            listOf(FestivalKind.TREE, FestivalKind.SUNRISE), MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG,
            LocalDate.of(2026, 11, 25), listOf(FestivalKind.SUNRISE), FestivalExposure.PUBLIC,
        )).thenReturn(festivals)
    }

    private fun serviceWithPromotion() = createService(
        NorthPortPinService(
            NorthPortPinProperties(
                enabled = true,
                latitude = (MIN_LAT + MAX_LAT) / 2,
                longitude = (MIN_LNG + MAX_LNG) / 2,
                linkUrl = "https://example.com/north-port",
            ),
        ),
    )

    private fun stubNoAttractions() {
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(baseDate)
        `when`(attractionRepository.findVisibleInBoundingBoxByContentTypes(setOf("12"), emptySet(), MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG))
            .thenReturn(emptyList())
    }

    private fun stubAttractionEstimates(vararg estimates: SeasonalBloomEstimate) {
        `when`(seasonalBloomEstimateRepository.findByBaseDateAndAttractionIdIn(baseDate, listOf(ATTRACTION_ID)))
            .thenReturn(estimates.toList())
    }

    private fun stubMaterializedSpot(spotId: Long) {
        val spot = localSpot(spotId, "명소형스팟").also {
            ReflectionTestUtils.setField(it, "type", SpotType.ATTRACTION)
            ReflectionTestUtils.setField(it, "attractionId", ATTRACTION_ID)
        }
        `when`(spotRepository.findByTypeAndAttractionIdIn(SpotType.ATTRACTION, listOf(ATTRACTION_ID)))
            .thenReturn(listOf(spot))
    }

    private fun stubNoLocalSpots() {
        `when`(spotRepository.findVisibleInBoundingBox(SpotType.LOCAL, MIN_LAT, MAX_LAT, MIN_LNG, MAX_LNG))
            .thenReturn(emptyList())
    }

    private fun attraction(id: Long, title: String): Attraction {
        val attraction = Attraction(
            tourApiContentId = "c-$id",
            title = title,
            latitude = 37.55,
            longitude = 126.98,
        )
        ReflectionTestUtils.setField(attraction, "id", id)
        return attraction
    }

    private fun localSpot(id: Long, name: String): Spot {
        val spot = Spot(
            type = SpotType.LOCAL,
            name = name,
            latitude = 37.56,
            longitude = 126.99,
        )
        ReflectionTestUtils.setField(spot, "id", id)
        return spot
    }

    private fun estimate(
        category: BloomCategory,
        status: BloomStatus,
        confidence: Double,
        peakStart: LocalDate? = null,
        peakEnd: LocalDate? = null,
    ) = SeasonalBloomEstimate(
        attractionId = ATTRACTION_ID,
        bloomCategory = category,
        baseDate = baseDate,
        status = status,
        confidence = confidence,
        chosenEstimator = Estimator.CALENDAR,
        peakStartDate = peakStart,
        peakEndDate = peakEnd,
    )

    private fun record(id: Long, spotId: Long, visitedDate: LocalDate, stage: BloomStage): SpotRecord {
        val record = SpotRecord(
            spotId = spotId,
            userId = 7L,
            visitedDate = visitedDate,
            bloomStage = stage,
            status = SpotRecordStatus.PUBLISHED,
        )
        ReflectionTestUtils.setField(record, "id", id)
        return record
    }

    private fun plant(id: Long, category: BloomCategory): Plant {
        val plant = Plant(name = "p-$id", status = PlantStatus.ACTIVE, bloomCategory = category)
        ReflectionTestUtils.setField(plant, "id", id)
        return plant
    }

    companion object {
        private val KST: ZoneId = ZoneId.of("Asia/Seoul")
        private const val ATTRACTION_ID = 501L
        private const val SPOT_ID = 100L
        private const val MIN_LAT = 37.4
        private const val MAX_LAT = 37.7
        private const val MIN_LNG = 126.8
        private const val MAX_LNG = 127.1

        /** 동네 신호 resolver 의 오늘(2026-04-02 KST) 기준 30일 유효 기간 시작일과 작성 시각 경계. */
        private val OBSERVED_FROM: LocalDate = LocalDate.of(2026, 3, 3)
        private val CREATED_FROM: Instant = OBSERVED_FROM.atStartOfDay(ZoneOffset.UTC).toInstant()
    }
}
