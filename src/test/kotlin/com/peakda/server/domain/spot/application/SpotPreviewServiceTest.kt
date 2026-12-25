package com.peakda.server.domain.spot.application

import com.peakda.server.domain.attraction.entity.Attraction
import com.peakda.server.domain.attraction.repository.AttractionRepository
import com.peakda.server.domain.seasonal.application.BloomBaseDateResolver
import com.peakda.server.domain.seasonal.application.LocalSpotBloomResolver
import com.peakda.server.domain.seasonal.application.LocalSpotBloomProperties
import com.peakda.server.domain.seasonal.entity.BloomCategory
import com.peakda.server.domain.seasonal.entity.BloomStatus
import com.peakda.server.domain.seasonal.entity.Estimator
import com.peakda.server.domain.seasonal.entity.SeasonalBloomEstimate
import com.peakda.server.domain.seasonal.repository.SeasonalBloomEstimateRepository
import com.peakda.server.domain.spot.entity.BloomStage
import com.peakda.server.domain.spot.entity.Plant
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotFavorite
import com.peakda.server.domain.spot.entity.SpotRecord
import com.peakda.server.domain.spot.entity.SpotRecordPlant
import com.peakda.server.domain.spot.entity.SpotRecordPlantId
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.repository.PlantRepository
import com.peakda.server.domain.spot.repository.SpotFavoriteRepository
import com.peakda.server.domain.spot.repository.SpotRecordPhotoRepository
import com.peakda.server.domain.spot.repository.SpotRecordPlantRepository
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import com.peakda.server.domain.spot.repository.SpotRecordCount
import com.peakda.server.domain.spot.repository.SpotRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.anyList
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.test.util.ReflectionTestUtils
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class SpotPreviewServiceTest {

    private val spotRepository = mock(SpotRepository::class.java)
    private val attractionRepository = mock(AttractionRepository::class.java)
    private val seasonalBloomEstimateRepository = mock(SeasonalBloomEstimateRepository::class.java)
    private val bloomBaseDateResolver = mock(BloomBaseDateResolver::class.java)
    private val spotRecordRepository = mock(SpotRecordRepository::class.java)
    private val spotRecordPlantRepository = mock(SpotRecordPlantRepository::class.java)
    private val plantRepository = mock(PlantRepository::class.java)
    private val spotRecordPhotoRepository = mock(SpotRecordPhotoRepository::class.java)
    private val spotRecordPhotoUrlResolver = mock(SpotRecordPhotoUrlResolver::class.java)
    private val spotFavoriteRepository = mock(SpotFavoriteRepository::class.java)
    private val spotThumbnailResolver = SpotThumbnailResolver(
        attractionRepository,
        spotRecordRepository,
        spotRecordPhotoRepository,
        spotRecordPhotoUrlResolver,
    )

    private val localSpotBloomResolver = LocalSpotBloomResolver(
        spotRecordRepository,
        spotRecordPlantRepository,
        plantRepository,
        LocalSpotBloomProperties(),
        Clock.fixed(LocalDate.of(2026, 3, 30).atStartOfDay(KST).toInstant(), KST),
    )

    private val service = SpotPreviewService(
        spotRepository,
        seasonalBloomEstimateRepository,
        bloomBaseDateResolver,
        spotRecordRepository,
        localSpotBloomResolver,
        spotThumbnailResolver,
        spotRecordPhotoRepository,
        spotRecordPhotoUrlResolver,
        spotFavoriteRepository,
    )

    private val baseDate = LocalDate.of(2026, 3, 30)

    @Test
    fun `명소형 스팟은 시즌이 남은 가장 강한 추정을 뱃지로, 명소 대표사진을 썸네일로 채운다`() {
        val spot = attractionSpot(SPOT_ID, ATTRACTION_ID)
        `when`(spotRepository.findAllById(listOf(SPOT_ID))).thenReturn(listOf(spot))
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(baseDate)
        `when`(seasonalBloomEstimateRepository.findByBaseDateAndAttractionIdIn(baseDate, listOf(ATTRACTION_ID)))
            .thenReturn(
                listOf(
                    estimate(BloomCategory.AZALEA_KR, BloomStatus.ENDED, confidence = 0.95),
                    estimate(BloomCategory.CHERRY, BloomStatus.PEAK, confidence = 0.8),
                ),
            )
        `when`(attractionRepository.findAllById(listOf(ATTRACTION_ID)))
            .thenReturn(listOf(attraction(ATTRACTION_ID, "https://img/primary.jpg")))
        `when`(spotRecordPhotoRepository.findRecentPhotosBySpotIds(listOf(SPOT_ID), SpotRecordStatus.PUBLISHED.name, 4))
            .thenReturn(listOf(photo(SPOT_ID, "key-record")))
        `when`(spotRecordPhotoUrlResolver.thumbnailUrl("key-record")).thenReturn("https://rec/record.jpg")

        val response = service.preview(listOf(SPOT_ID), category = null, lat = null, lng = null)

        assertThat(response.items).hasSize(1)
        val item = response.items.first()
        assertThat(item.badge?.category).isEqualTo(BloomCategory.CHERRY)
        assertThat(item.badge?.status).isEqualTo(BloomStatus.PEAK)
        assertThat(item.thumbnailUrl).isEqualTo("https://img/primary.jpg")
        assertThat(item.photoUrls).containsExactly("https://img/primary.jpg", "https://rec/record.jpg")
        assertThat(item.distanceMeters).isNull()
    }

    @Test
    fun `명소형 스팟은 다섯 단계 뱃지를 시즌·신뢰도 순으로 반환한다`() {
        val spot = attractionSpot(SPOT_ID, ATTRACTION_ID)
        `when`(spotRepository.findAllById(listOf(SPOT_ID))).thenReturn(listOf(spot))
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(baseDate)
        `when`(seasonalBloomEstimateRepository.findByBaseDateAndAttractionIdIn(baseDate, listOf(ATTRACTION_ID)))
            .thenReturn(
                listOf(
                    estimate(BloomCategory.AZALEA_KR, BloomStatus.STARTED, confidence = 0.99),
                    estimate(BloomCategory.CHERRY, BloomStatus.PEAK, confidence = 0.7, peakStart = baseDate, peakEnd = baseDate.plusDays(3)),
                    estimate(BloomCategory.PLUM, BloomStatus.ENDED, confidence = 1.0),
                ),
            )

        val item = service.preview(listOf(SPOT_ID), categories = null, status = null, lat = null, lng = null, userId = USER_ID)
            .items.single()

        // 신뢰도 0.99 의 STARTED 가 0.7 의 PEAK 보다 앞서고, 이미 진 PLUM 은 신뢰도 1.0 이어도 맨 뒤다.
        assertThat(item.badges.map { it.category })
            .containsExactly(BloomCategory.AZALEA_KR, BloomCategory.CHERRY, BloomCategory.PLUM)
        assertThat(item.badge).isEqualTo(item.badges.first())
        assertThat(item.badges[1].peakDurationDays).isEqualTo(4)
    }

    @Test
    fun `대표 상태는 프리뷰 첫 뱃지와 같고 추정이 없는 스팟은 빠진다`() {
        val spot = attractionSpot(SPOT_ID, ATTRACTION_ID)
        val noEstimate = attractionSpot(SPOT_ID + 1, ATTRACTION_ID + 1)
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(baseDate)
        `when`(seasonalBloomEstimateRepository.findByBaseDateAndAttractionIdIn(baseDate, listOf(ATTRACTION_ID, ATTRACTION_ID + 1)))
            .thenReturn(
                listOf(
                    estimate(BloomCategory.AZALEA_KR, BloomStatus.ENDED, confidence = 0.95),
                    estimate(BloomCategory.CHERRY, BloomStatus.PEAK, confidence = 0.8),
                ),
            )

        val statuses = service.representativeStatuses(listOf(spot, noEstimate))

        assertThat(statuses).containsExactlyEntriesOf(mapOf(SPOT_ID to BloomStatus.PEAK))
    }

    @Test
    fun `status 필터 후 뱃지가 비면 스팟 자체를 제외한다`() {
        val spot = attractionSpot(SPOT_ID, ATTRACTION_ID)
        `when`(spotRepository.findAllById(listOf(SPOT_ID))).thenReturn(listOf(spot))
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(baseDate)
        `when`(seasonalBloomEstimateRepository.findByBaseDateAndAttractionIdIn(baseDate, listOf(ATTRACTION_ID)))
            .thenReturn(listOf(estimate(BloomCategory.CHERRY, BloomStatus.PEAK, confidence = 0.9)))

        val response = service.preview(
            listOf(SPOT_ID),
            categories = null,
            status = BloomStatus.PREPARING,
            lat = null,
            lng = null,
            userId = USER_ID,
        )

        assertThat(response.items).isEmpty()
    }

    @Test
    fun `사진은 스팟당 최대 4장이고 찜 상태와 기록수는 배치 결과로 채우며 요청 순서를 보존한다`() {
        val first = localSpot(SPOT_ID)
        val second = localSpot(SECOND_SPOT_ID)
        `when`(spotRepository.findAllById(listOf(SPOT_ID, SECOND_SPOT_ID))).thenReturn(listOf(second, first))
        `when`(spotRecordPhotoRepository.findRecentPhotosBySpotIds(listOf(SECOND_SPOT_ID, SPOT_ID), SpotRecordStatus.PUBLISHED.name, 4))
            .thenReturn((1..5).map { photo(SPOT_ID, "key-$it") })
        (1..5).forEach { `when`(spotRecordPhotoUrlResolver.thumbnailUrl("key-$it")).thenReturn("https://rec/$it.jpg") }
        `when`(spotFavoriteRepository.findByUserIdAndSpotIdIn(USER_ID, listOf(SPOT_ID, SECOND_SPOT_ID)))
            .thenReturn(listOf(SpotFavorite(userId = USER_ID, spotId = SPOT_ID, notifyEnabled = true)))
        `when`(spotRecordRepository.countBySpotIdInAndStatus(listOf(SPOT_ID, SECOND_SPOT_ID), SpotRecordStatus.PUBLISHED))
            .thenReturn(listOf(recordCount(SPOT_ID, 5)))

        val response = service.preview(
            listOf(SPOT_ID, SECOND_SPOT_ID),
            categories = null,
            status = null,
            lat = null,
            lng = null,
            userId = USER_ID,
        )

        assertThat(response.items.map { it.spotId }).containsExactly(SPOT_ID, SECOND_SPOT_ID)
        assertThat(response.items.first().photoUrls).containsExactly("https://rec/1.jpg", "https://rec/2.jpg", "https://rec/3.jpg", "https://rec/4.jpg")
        assertThat(response.items.first().thumbnailUrl).isEqualTo("https://rec/1.jpg")
        assertThat(response.items.first().favorited).isTrue()
        assertThat(response.items.first().notifyEnabled).isTrue()
        assertThat(response.items.first().recordCount).isEqualTo(5)
        assertThat(response.items[1].favorited).isFalse()
    }

    @Test
    fun `명소 썸네일은 관광공사 썸네일을 원본보다 먼저 쓴다`() {
        val spot = attractionSpot(SPOT_ID, ATTRACTION_ID)
        `when`(spotRepository.findAllById(listOf(SPOT_ID))).thenReturn(listOf(spot))
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(null)
        `when`(attractionRepository.findAllById(listOf(ATTRACTION_ID))).thenReturn(
            listOf(attraction(ATTRACTION_ID, "https://img/primary.jpg", thumbnailImageUrl = "https://img/thumb.jpg")),
        )

        val response = service.preview(listOf(SPOT_ID), category = null, lat = null, lng = null)

        assertThat(response.items.single().thumbnailUrl).isEqualTo("https://img/thumb.jpg")
    }

    @Test
    fun `동네형 스팟은 카테고리 매칭되는 최근 게시 기록을 뱃지로, 최신 기록 사진을 썸네일로 채운다`() {
        val spot = localSpot(SPOT_ID)
        `when`(spotRepository.findAllById(listOf(SPOT_ID))).thenReturn(listOf(spot))
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(null)

        val rec1 = record(1L, SPOT_ID, LocalDate.of(2026, 3, 20), BloomStage.EARLY)
        val rec2 = record(2L, SPOT_ID, LocalDate.of(2026, 3, 28), BloomStage.PEAK)
        `when`(spotRecordRepository.findBySpotIdInAndStatus(listOf(SPOT_ID), SpotRecordStatus.PUBLISHED))
            .thenReturn(listOf(rec1, rec2))
        `when`(spotRecordRepository.findBloomObservationsSince(listOf(SPOT_ID), SpotRecordStatus.PUBLISHED, OBSERVED_FROM, CREATED_FROM))
            .thenReturn(listOf(rec1, rec2))
        `when`(spotRecordPlantRepository.findByIdSpotRecordIdIn(anyList())).thenReturn(
            listOf(
                SpotRecordPlant(SpotRecordPlantId(1L, 10L)),
                SpotRecordPlant(SpotRecordPlantId(2L, 10L)),
            ),
        )
        `when`(plantRepository.findAllById(setOf(10L))).thenReturn(listOf(plant(10L, BloomCategory.CHERRY)))
        `when`(spotRecordPhotoRepository.findRecentPhotosBySpotIds(listOf(SPOT_ID), SpotRecordStatus.PUBLISHED.name, 4))
            .thenReturn(listOf(photo(spotId = SPOT_ID, objectKey = "key-2")))
        `when`(spotRecordPhotoUrlResolver.thumbnailUrl("key-2")).thenReturn("https://rec/2.jpg")

        val response = service.preview(listOf(SPOT_ID), category = null, lat = null, lng = null)

        val item = response.items.first()
        assertThat(item.badge?.category).isEqualTo(BloomCategory.CHERRY)
        assertThat(item.badge?.status).isEqualTo(BloomStatus.PEAK)
        assertThat(item.thumbnailUrl).isEqualTo("https://rec/2.jpg")
    }

    @Test
    fun `category 필터에 맞는 기록이 없으면 뱃지는 null 이다`() {
        val spot = localSpot(SPOT_ID)
        `when`(spotRepository.findAllById(listOf(SPOT_ID))).thenReturn(listOf(spot))
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(null)

        val rec = record(1L, SPOT_ID, LocalDate.of(2026, 3, 28), BloomStage.PEAK)
        `when`(spotRecordRepository.findBySpotIdInAndStatus(listOf(SPOT_ID), SpotRecordStatus.PUBLISHED))
            .thenReturn(listOf(rec))
        `when`(spotRecordRepository.findBloomObservationsSince(listOf(SPOT_ID), SpotRecordStatus.PUBLISHED, OBSERVED_FROM, CREATED_FROM))
            .thenReturn(listOf(rec))
        `when`(spotRecordPlantRepository.findByIdSpotRecordIdIn(anyList()))
            .thenReturn(listOf(SpotRecordPlant(SpotRecordPlantId(1L, 10L))))
        `when`(plantRepository.findAllById(setOf(10L))).thenReturn(listOf(plant(10L, BloomCategory.CHERRY)))
        `when`(spotRecordPhotoRepository.findBySpotRecordIdIn(listOf(1L))).thenReturn(emptyList())

        val response = service.preview(listOf(SPOT_ID), category = BloomCategory.AZALEA_KR, lat = null, lng = null)

        assertThat(response.items.first().badge).isNull()
    }

    @Test
    fun `좌표가 주어지면 거리를 계산하고, 존재하지 않는 스팟은 결과에서 제외한다`() {
        val spot = localSpot(SPOT_ID, latitude = 37.55, longitude = 126.98)
        `when`(spotRepository.findAllById(listOf(SPOT_ID, MISSING_SPOT_ID))).thenReturn(listOf(spot))
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(null)

        val response = service.preview(listOf(SPOT_ID, MISSING_SPOT_ID), category = null, lat = 37.55, lng = 126.98)

        assertThat(response.items).hasSize(1)
        assertThat(response.items.first().spotId).isEqualTo(SPOT_ID)
        assertThat(response.items.first().distanceMeters).isEqualTo(0.0, org.assertj.core.data.Offset.offset(1e-6))
    }

    @Test
    fun `비로그인 프리뷰는 찜을 조회하지 않고 기본 상태를 반환한다`() {
        val spot = localSpot(SPOT_ID)
        `when`(spotRepository.findAllById(listOf(SPOT_ID))).thenReturn(listOf(spot))
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(null)
        `when`(spotRecordRepository.findBySpotIdInAndStatus(listOf(SPOT_ID), SpotRecordStatus.PUBLISHED))
            .thenReturn(emptyList())
        `when`(spotRecordPhotoRepository.findRecentPhotosBySpotIds(listOf(SPOT_ID), SpotRecordStatus.PUBLISHED.name, 4))
            .thenReturn(emptyList())
        `when`(spotRecordRepository.countBySpotIdInAndStatus(listOf(SPOT_ID), SpotRecordStatus.PUBLISHED))
            .thenReturn(emptyList())

        val item = service.preview(
            listOf(SPOT_ID),
            categories = null,
            status = null,
            lat = null,
            lng = null,
            userId = null,
        ).items.single()

        assertThat(item.favorited).isFalse()
        assertThat(item.notifyEnabled).isFalse()
        verify(spotFavoriteRepository, never()).findByUserIdAndSpotIdIn(
            org.mockito.ArgumentMatchers.anyLong(),
            org.mockito.ArgumentMatchers.anyList(),
        )
    }

    // --- fixtures ---

    private fun attractionSpot(id: Long, attractionId: Long): Spot {
        val spot = Spot(
            type = SpotType.ATTRACTION,
            attractionId = attractionId,
            name = "남산",
            latitude = 37.55,
            longitude = 126.98,
        )
        ReflectionTestUtils.setField(spot, "id", id)
        return spot
    }

    private fun localSpot(id: Long, latitude: Double = 37.56, longitude: Double = 126.99): Spot {
        val spot = Spot(
            type = SpotType.LOCAL,
            name = "벚꽃길",
            latitude = latitude,
            longitude = longitude,
        )
        ReflectionTestUtils.setField(spot, "id", id)
        return spot
    }

    private fun attraction(id: Long, primaryImageUrl: String?, thumbnailImageUrl: String? = null): Attraction {
        val attraction = Attraction(
            tourApiContentId = "c-$id",
            title = "남산",
            latitude = 37.55,
            longitude = 126.98,
            primaryImageUrl = primaryImageUrl,
            thumbnailImageUrl = thumbnailImageUrl,
        )
        ReflectionTestUtils.setField(attraction, "id", id)
        return attraction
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

    private fun photo(spotId: Long, objectKey: String) = object : com.peakda.server.domain.spot.repository.SpotPhoto {
        override val spotId: Long = spotId
        override val objectKey: String = objectKey
    }

    private fun recordCount(spotId: Long, count: Long) = object : SpotRecordCount {
        override val spotId: Long = spotId
        override val recordCount: Long = count
    }

    companion object {
        private val KST: ZoneId = ZoneId.of("Asia/Seoul")
        private const val SPOT_ID = 100L
        private const val MISSING_SPOT_ID = 999L
        private const val SECOND_SPOT_ID = 200L
        private const val ATTRACTION_ID = 501L
        private const val USER_ID = 7L

        /** 동네 신호 resolver 의 오늘(2026-03-30 KST) 기준 30일 유효 기간 시작일과 작성 시각 경계. */
        private val OBSERVED_FROM: LocalDate = LocalDate.of(2026, 2, 28)
        private val CREATED_FROM: Instant = OBSERVED_FROM.atStartOfDay(ZoneOffset.UTC).toInstant()
    }
}
