package com.peakda.server.domain.explore.application

import com.peakda.server.common.storage.ObjectKeyUrlResolver
import com.peakda.server.common.page.PageRequest
import com.peakda.server.domain.attraction.entity.Attraction
import com.peakda.server.domain.attraction.repository.AttractionRepository
import com.peakda.server.domain.curation.application.CurationQueryService
import com.peakda.server.domain.curation.presentation.response.CurationCardResponse
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.application.FestivalDetailProperties
import com.peakda.server.domain.festival.application.FestivalExposure
import com.peakda.server.domain.festival.application.FestivalPhase
import com.peakda.server.domain.festival.entity.FestivalEditorial
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.entity.FestivalTheme
import com.peakda.server.domain.festival.application.FestivalClassification
import com.peakda.server.domain.festival.repository.FestivalEditorialRepository
import com.peakda.server.domain.festival.repository.FestivalRepository
import com.peakda.server.domain.seasonal.application.BloomBaseDateResolver
import com.peakda.server.domain.seasonal.entity.BloomCategory
import com.peakda.server.domain.seasonal.entity.BloomStatus
import com.peakda.server.domain.seasonal.entity.Estimator
import com.peakda.server.domain.seasonal.entity.SeasonalBloomEstimate
import com.peakda.server.domain.seasonal.repository.SeasonalBloomEstimateRepository
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotFavorite
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.repository.SpotFavoriteRepository
import com.peakda.server.domain.spot.repository.SpotRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockingDetails
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.Mockito.doReturn
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest as SpringPageRequest
import org.springframework.test.util.ReflectionTestUtils
import java.time.Instant
import java.time.LocalDate

class ExploreServiceTest {

    private val seasonalBloomEstimateRepository = mock(SeasonalBloomEstimateRepository::class.java)
    private val bloomBaseDateResolver = mock(BloomBaseDateResolver::class.java)
    private val attractionRepository = mock(AttractionRepository::class.java)
    private val spotRepository = mock(SpotRepository::class.java)
    private val spotFavoriteRepository = mock(SpotFavoriteRepository::class.java)
    private val festivalRepository = mock(FestivalRepository::class.java)
    private val festivalEditorialRepository = mock(FestivalEditorialRepository::class.java)
    private val objectKeyUrlResolver = mock(ObjectKeyUrlResolver::class.java)
    private val curationQueryService = mock(CurationQueryService::class.java)
    private val properties = ExploreProperties(
        peakNowSize = 3,
        nextWeekSize = 5,
        festivalSize = 3,
        festivalCandidateSize = 20,
        curationSize = 5,
    )
    private val service = ExploreService(
        seasonalBloomEstimateRepository,
        bloomBaseDateResolver,
        attractionRepository,
        spotRepository,
        spotFavoriteRepository,
        festivalRepository,
        festivalEditorialRepository,
        objectKeyUrlResolver,
        FestivalDetailProperties(endingSoonDays = 7),
        curationQueryService,
        properties,
    )
    private val peakPageable = SpringPageRequest.of(0, 3)
    private val nextWeekPageable = SpringPageRequest.of(0, 5)
    private val festivalPageable = SpringPageRequest.of(0, 20)
    private val curationPageable = SpringPageRequest.of(0, 5)

    @Test
    fun `산출 기준일이 없으면 스팟은 비고 축제와 큐레이션은 채운다`() {
        val festival = festival(701L, "진해 군항제", TODAY.minusDays(1), TODAY.plusDays(4))
        val curation = curationCard()
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(null)
        `when`(festivalRepository.findExploreCandidates(TODAY, TODAY.plusDays(14), null, FestivalExposure.PUBLIC, festivalPageable)).thenReturn(listOf(festival))
        `when`(curationQueryService.cards(curationPageable)).thenReturn(PageImpl(listOf(curation)))

        val response = service.explore(USER_ID, category = null, today = TODAY)

        assertThat(response.baseDate).isNull()
        assertThat(response.peakNow).isEmpty()
        assertThat(response.nextWeek).isEmpty()
        assertThat(response.festivals.map { it.festivalId }).containsExactly(701L)
        assertThat(response.curations).containsExactly(curation)
        verify(seasonalBloomEstimateRepository, never()).findAttractionIdsByBaseDateAndStatus(
            BASE_DATE,
            BloomStatus.PEAK,
            peakPageable,
        )
    }

    @Test
    fun `비로그인 탐색은 스팟을 반환하되 찜을 조회하지 않는다`() {
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(BASE_DATE)
        `when`(
            seasonalBloomEstimateRepository.findAttractionIdsByBaseDateAndStatus(BASE_DATE, BloomStatus.PEAK, peakPageable),
        ).thenReturn(PageImpl(listOf(1L), peakPageable, 1))
        `when`(
            seasonalBloomEstimateRepository.findAttractionIdsByBaseDateAndStatus(BASE_DATE, BloomStatus.STARTED, nextWeekPageable),
        ).thenReturn(PageImpl(emptyList(), nextWeekPageable, 0))
        `when`(seasonalBloomEstimateRepository.findByBaseDateAndAttractionIdIn(BASE_DATE, listOf(1L)))
            .thenReturn(listOf(estimate(1L, BloomCategory.CHERRY, BloomStatus.PEAK)))
        `when`(attractionRepository.findAllById(listOf(1L))).thenReturn(listOf(attraction(1L, "남산")))
        `when`(spotRepository.findByTypeAndAttractionIdIn(SpotType.ATTRACTION, listOf(1L)))
            .thenReturn(listOf(spot(101L, 1L)))
        stubFestivalAndCuration()

        val response = service.explore(null, category = null, today = TODAY)

        assertThat(response.peakNow.single().favorited).isFalse()
        assertThat(response.peakNow.single().notifyEnabled).isFalse()
        verify(spotFavoriteRepository, never()).findByUserIdAndSpotIdIn(
            org.mockito.ArgumentMatchers.anyLong(),
            org.mockito.ArgumentMatchers.anyList(),
        )
    }

    @Test
    fun `스팟 카드 이미지는 관광공사 썸네일을 원본보다 먼저 쓰고 없으면 원본을 쓴다`() {
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(BASE_DATE)
        `when`(
            seasonalBloomEstimateRepository.findAttractionIdsByBaseDateAndStatus(BASE_DATE, BloomStatus.PEAK, peakPageable),
        ).thenReturn(PageImpl(listOf(1L, 2L), peakPageable, 2))
        `when`(
            seasonalBloomEstimateRepository.findAttractionIdsByBaseDateAndStatus(BASE_DATE, BloomStatus.STARTED, nextWeekPageable),
        ).thenReturn(PageImpl(emptyList(), nextWeekPageable, 0))
        `when`(seasonalBloomEstimateRepository.findByBaseDateAndAttractionIdIn(BASE_DATE, listOf(1L, 2L)))
            .thenReturn(
                listOf(
                    estimate(1L, BloomCategory.CHERRY, BloomStatus.PEAK),
                    estimate(2L, BloomCategory.CHERRY, BloomStatus.PEAK),
                ),
            )
        `when`(attractionRepository.findAllById(listOf(1L, 2L))).thenReturn(
            listOf(
                attraction(1L, "남산", thumbnailImageUrl = "https://img/1_thumb.jpg"),
                attraction(2L, "북악산"),
            ),
        )
        `when`(spotRepository.findByTypeAndAttractionIdIn(SpotType.ATTRACTION, listOf(1L, 2L)))
            .thenReturn(emptyList())
        stubFestivalAndCuration()

        val response = service.explore(null, category = null, today = TODAY)

        assertThat(response.peakNow.map { it.thumbnailUrl })
            .containsExactly("https://img/1_thumb.jpg", "https://img/2.jpg")
    }

    @Test
    fun `절정과 다음 주 섹션은 각각 PEAK와 STARTED 상태로 정해진 크기만큼 조회한다`() {
        stubEmptyExplore()

        service.explore(USER_ID, category = null, today = TODAY)

        verify(seasonalBloomEstimateRepository).findAttractionIdsByBaseDateAndStatus(
            BASE_DATE,
            BloomStatus.PEAK,
            peakPageable,
        )
        verify(seasonalBloomEstimateRepository).findAttractionIdsByBaseDateAndStatus(
            BASE_DATE,
            BloomStatus.STARTED,
            nextWeekPageable,
        )
    }

    @Test
    fun `명소별 최고 신뢰도 추정을 고르고 동률은 카테고리 이름 오름차순으로 고정한다`() {
        stubFestivalAndCuration()
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(BASE_DATE)
        `when`(
            seasonalBloomEstimateRepository.findAttractionIdsByBaseDateAndStatus(
                BASE_DATE,
                BloomStatus.PEAK,
                peakPageable,
            ),
        ).thenReturn(PageImpl(listOf(1L, 2L), peakPageable, 2))
        `when`(
            seasonalBloomEstimateRepository.findAttractionIdsByBaseDateAndStatus(
                BASE_DATE,
                BloomStatus.STARTED,
                nextWeekPageable,
            ),
        ).thenReturn(PageImpl(emptyList(), nextWeekPageable, 0))
        `when`(
            seasonalBloomEstimateRepository.findByBaseDateAndAttractionIdIn(BASE_DATE, listOf(1L, 2L)),
        ).thenReturn(
            listOf(
                estimate(1L, BloomCategory.CHERRY, BloomStatus.PEAK, confidence = 0.8),
                estimate(1L, BloomCategory.PLUM, BloomStatus.PEAK, confidence = 0.9),
                estimate(2L, BloomCategory.PLUM, BloomStatus.PEAK, confidence = 0.7),
                estimate(2L, BloomCategory.AZALEA, BloomStatus.PEAK, confidence = 0.7),
            ),
        )
        `when`(attractionRepository.findAllById(listOf(1L, 2L))).thenReturn(
            listOf(attraction(1L, "첫 명소"), attraction(2L, "둘째 명소")),
        )
        `when`(spotRepository.findByTypeAndAttractionIdIn(SpotType.ATTRACTION, listOf(1L, 2L)))
            .thenReturn(emptyList())

        val response = service.explore(USER_ID, category = null, today = TODAY)

        assertThat(response.peakNow.map { it.category })
            .containsExactly(BloomCategory.PLUM, BloomCategory.AZALEA)
    }

    @Test
    fun `없는 명소와 비노출 명소는 제외해도 원본 페이지 메타를 유지한다`() {
        val request = PageRequest(page = 1, size = 3)
        val pageable = request.toPageable()
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(BASE_DATE)
        `when`(
            seasonalBloomEstimateRepository.findAttractionIdsByBaseDateAndStatus(
                BASE_DATE,
                BloomStatus.PEAK,
                pageable,
            ),
        ).thenReturn(PageImpl(listOf(1L, 2L, 3L), pageable, 8))
        `when`(
            seasonalBloomEstimateRepository.findByBaseDateAndAttractionIdIn(BASE_DATE, listOf(1L, 2L, 3L)),
        ).thenReturn(
            listOf(
                estimate(1L, BloomCategory.CHERRY, BloomStatus.PEAK),
                estimate(2L, BloomCategory.PLUM, BloomStatus.PEAK),
                estimate(3L, BloomCategory.CANOLA, BloomStatus.PEAK),
            ),
        )
        `when`(attractionRepository.findAllById(listOf(1L, 2L, 3L))).thenReturn(
            listOf(attraction(1L, "노출"), attraction(3L, "비노출", visible = false)),
        )
        `when`(spotRepository.findByTypeAndAttractionIdIn(SpotType.ATTRACTION, listOf(1L, 2L, 3L)))
            .thenReturn(emptyList())

        val response = service.spots(USER_ID, ExploreSection.PEAK_NOW, category = null, request)

        assertThat(response.content.map { it.attractionId }).containsExactly(1L)
        assertThat(response.page).isEqualTo(1)
        assertThat(response.size).isEqualTo(3)
        assertThat(response.totalElements).isEqualTo(8)
        assertThat(response.totalPages).isEqualTo(3)
        assertThat(response.hasNext).isTrue()
    }

    @Test
    fun `스팟과 찜을 두 섹션 id로 한 번에 조회해 찜과 알림 상태를 채운다`() {
        stubFestivalAndCuration()
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(BASE_DATE)
        `when`(
            seasonalBloomEstimateRepository.findAttractionIdsByBaseDateAndStatus(
                BASE_DATE,
                BloomStatus.PEAK,
                peakPageable,
            ),
        ).thenReturn(PageImpl(listOf(1L), peakPageable, 1))
        `when`(
            seasonalBloomEstimateRepository.findAttractionIdsByBaseDateAndStatus(
                BASE_DATE,
                BloomStatus.STARTED,
                nextWeekPageable,
            ),
        ).thenReturn(PageImpl(listOf(2L, 3L), nextWeekPageable, 2))
        `when`(seasonalBloomEstimateRepository.findByBaseDateAndAttractionIdIn(BASE_DATE, listOf(1L)))
            .thenReturn(listOf(estimate(1L, BloomCategory.CHERRY, BloomStatus.PEAK)))
        `when`(seasonalBloomEstimateRepository.findByBaseDateAndAttractionIdIn(BASE_DATE, listOf(2L, 3L)))
            .thenReturn(
                listOf(
                    estimate(2L, BloomCategory.PLUM, BloomStatus.STARTED),
                    estimate(3L, BloomCategory.CANOLA, BloomStatus.STARTED),
                ),
            )
        `when`(attractionRepository.findAllById(listOf(1L, 2L, 3L))).thenReturn(
            listOf(attraction(1L, "절정"), attraction(2L, "피기 시작"), attraction(3L, "비노출 스팟")),
        )
        `when`(spotRepository.findByTypeAndAttractionIdIn(SpotType.ATTRACTION, listOf(1L, 2L, 3L))).thenReturn(
            listOf(
                spot(101L, 1L),
                spot(202L, 2L),
                spot(303L, 3L, visible = false),
            ),
        )
        `when`(spotFavoriteRepository.findByUserIdAndSpotIdIn(USER_ID, listOf(101L, 202L))).thenReturn(
            listOf(SpotFavorite(USER_ID, 101L, notifyEnabled = false)),
        )

        val response = service.explore(USER_ID, category = null, today = TODAY)

        assertThat(response.peakNow.single().spotId).isEqualTo(101L)
        assertThat(response.peakNow.single().favorited).isTrue()
        assertThat(response.peakNow.single().notifyEnabled).isFalse()
        assertThat(response.nextWeek.map { it.spotId }).containsExactly(202L, null)
        assertThat(response.nextWeek.map { it.favorited }).containsExactly(false, false)
        assertThat(response.nextWeek.map { it.notifyEnabled }).containsExactly(false, false)
        verify(attractionRepository, times(1)).findAllById(listOf(1L, 2L, 3L))
        verify(spotRepository, times(1)).findByTypeAndAttractionIdIn(SpotType.ATTRACTION, listOf(1L, 2L, 3L))
        verify(spotFavoriteRepository, times(1)).findByUserIdAndSpotIdIn(USER_ID, listOf(101L, 202L))
    }

    @Test
    fun `진행 중 꽃축제만 남겨 종료일과 지역 정보를 계산한다`() {
        val festivals = listOf(
            festival(
                701L,
                "진해 군항제",
                TODAY.minusDays(2),
                TODAY.plusDays(4),
                roadAddress = "경상남도 창원시 진해구 통신동",
            ),
            festival(
                702L,
                "국제 마라톤 대회",
                TODAY.minusDays(1),
                TODAY.plusDays(2),
                roadAddress = "서울특별시 중구 세종대로",
            ),
            festival(
                703L,
                "광양 매화 축제",
                TODAY,
                null,
                landLotAddress = "전라남도 광양시 다압면",
            ),
        )
        `when`(festivalRepository.findExploreCandidates(TODAY, TODAY.plusDays(14), null, FestivalExposure.PUBLIC, festivalPageable)).thenReturn(festivals)

        val response = service.festivals(category = null, today = TODAY)

        assertThat(response.items.map { it.festivalId }).containsExactly(703L, 701L)
        assertThat(response.items.map { it.endsInDays }).containsExactly(null, 4L)
        assertThat(response.items.map { it.region }).containsExactly("전라남도 광양시", "경상남도 창원시")
    }

    @Test
    fun `고정은 최신 고정순이고 고정 시각 동률과 미고정은 종료일과 id 순이다`() {
        val festivals = listOf(
            festival(706L, "벚꽃 축제 6", TODAY.minusDays(1), TODAY.plusDays(2)),
            festival(705L, "벚꽃 축제 5", TODAY.minusDays(1), TODAY.plusDays(1)),
            festival(704L, "벚꽃 축제 4", TODAY.minusDays(1), TODAY.plusDays(1)),
            festival(703L, "벚꽃 축제 3", TODAY.minusDays(1), TODAY.plusDays(4)),
            festival(702L, "벚꽃 축제 2", TODAY.minusDays(1), TODAY.plusDays(3)),
            festival(701L, "벚꽃 축제 1", TODAY.minusDays(1), TODAY.plusDays(5)),
        )
        val olderPin = Instant.parse("2026-04-01T01:00:00Z")
        val newestPin = olderPin.plusSeconds(60)
        val editorials = listOf(
            FestivalEditorial(festivalId = 701L, status = FestivalEditorialStatus.PUBLISHED, pinnedAt = newestPin),
            FestivalEditorial(festivalId = 702L, status = FestivalEditorialStatus.PUBLISHED, pinnedAt = olderPin),
            FestivalEditorial(festivalId = 703L, status = FestivalEditorialStatus.PUBLISHED, pinnedAt = olderPin),
        )
        `when`(festivalRepository.findExploreCandidates(TODAY, TODAY.plusDays(14), null, FestivalExposure.PUBLIC, festivalPageable)).thenReturn(festivals)
        `when`(festivalEditorialRepository.findByStatusAndPinnedAtIsNotNull(FestivalEditorialStatus.PUBLISHED))
            .thenReturn(editorials)
        `when`(festivalEditorialRepository.findByFestivalIdInAndStatus(
            festivals.mapNotNull { it.id }, FestivalEditorialStatus.PUBLISHED,
        )).thenReturn(editorials)
        `when`(curationQueryService.cards(curationPageable)).thenReturn(PageImpl(emptyList()))

        assertThat(service.festivals(null, TODAY).items.map { it.festivalId })
            .containsExactly(701L, 702L, 703L, 704L, 705L, 706L)
        assertThat(service.explore(null, null, TODAY).festivals.map { it.festivalId })
            .containsExactly(701L, 702L, 703L)
    }

    @Test
    fun `후보 밖의 고정 축제는 다시 조회하되 탐색 묶음이 없거나 기간 밖이면 올리지 않는다`() {
        val pinnedFestival = festival(801L, "벚꽃 축제", TODAY.minusDays(1), TODAY.plusDays(2))
        val pinnedMarathon = festival(802L, "국제 마라톤 대회", TODAY.minusDays(1), TODAY.plusDays(2))
        val pinnedEnded = festival(803L, "매화 축제", TODAY.minusDays(10), TODAY.minusDays(1))
        val pinAt = Instant.parse("2026-04-01T01:00:00Z")
        val editorials = listOf(801L, 802L, 803L).map {
            FestivalEditorial(festivalId = it, status = FestivalEditorialStatus.PUBLISHED, pinnedAt = pinAt)
        }
        `when`(festivalRepository.findExploreCandidates(TODAY, TODAY.plusDays(14), null, FestivalExposure.PUBLIC, festivalPageable)).thenReturn(emptyList())
        `when`(festivalEditorialRepository.findByStatusAndPinnedAtIsNotNull(FestivalEditorialStatus.PUBLISHED))
            .thenReturn(editorials)
        `when`(festivalRepository.findAllById(listOf(801L, 802L, 803L)))
            .thenReturn(listOf(pinnedFestival, pinnedMarathon, pinnedEnded))
        `when`(festivalEditorialRepository.findByFestivalIdInAndStatus(listOf(801L), FestivalEditorialStatus.PUBLISHED))
            .thenReturn(editorials.take(1))

        assertThat(service.festivals(null, TODAY).items.map { it.festivalId }).containsExactly(801L)
    }

    @Test
    fun `시작 전 축제는 진행 중 축제 뒤에 시작일 가까운 순으로 붙는다`() {
        val festivals = listOf(
            festival(701L, "벚꽃 축제", TODAY.minusDays(1), TODAY.plusDays(9)),
            festival(702L, "수국 축제", TODAY.plusDays(10), TODAY.plusDays(12)),
            festival(703L, "매화 축제", TODAY.plusDays(1), TODAY.plusDays(20)),
            festival(704L, "철쭉 축제", TODAY.minusDays(3), TODAY.plusDays(2)),
        )
        `when`(festivalRepository.findExploreCandidates(TODAY, TODAY.plusDays(14), null, FestivalExposure.PUBLIC, festivalPageable)).thenReturn(festivals)

        val items = service.festivals(null, TODAY).items

        assertThat(items.map { it.festivalId }).containsExactly(704L, 701L, 703L, 702L)
        assertThat(items.map { it.phase }).containsExactly(
            FestivalPhase.ENDING_SOON,
            FestivalPhase.ONGOING,
            FestivalPhase.UPCOMING,
            FestivalPhase.UPCOMING,
        )
    }

    @Test
    fun `꽃이 아닌 묶음은 묶음 표시 문구를 주고 꽃 카테고리는 비운다`() {
        val festivals = listOf(
            festival(701L, "광화문 크리스마스 마켓", TODAY.minusDays(1), TODAY.plusDays(20), kind = FestivalKind.TREE),
            festival(702L, "정동진 해맞이", TODAY.plusDays(5), TODAY.plusDays(5), kind = FestivalKind.SUNRISE),
            festival(703L, "서울 빛초롱 축제", TODAY.minusDays(1), TODAY.plusDays(3)),
            festival(704L, "대관령 눈꽃축제", TODAY.minusDays(1), TODAY.plusDays(4)),
            festival(705L, "화천 산천어 얼음 축제", TODAY.minusDays(1), TODAY.plusDays(5)),
        )
        `when`(festivalRepository.findExploreCandidates(TODAY, TODAY.plusDays(14), null, FestivalExposure.PUBLIC, festivalPageable)).thenReturn(festivals)

        val items = service.festivals(null, TODAY).items.associateBy { it.festivalId }

        assertThat(items.getValue(701L).theme).isEqualTo(FestivalTheme.TREE)
        assertThat(items.getValue(701L).displayName).isEqualTo("트리")
        assertThat(items.getValue(701L).category).isNull()
        assertThat(items.getValue(702L).displayName).isEqualTo("일출")
        assertThat(items.getValue(703L).theme).isEqualTo(FestivalTheme.LIGHT)
        assertThat(items.getValue(703L).displayName).isEqualTo("빛")
        assertThat(items.getValue(704L).theme).isEqualTo(FestivalTheme.SNOW)
        assertThat(items.getValue(705L).theme).isEqualTo(FestivalTheme.ICE)
    }

    @Test
    fun `일정 미정 행사는 목록 맨 뒤에 시작일 순으로 두고 메인에서는 뺀다`() {
        val festivals = listOf(
            festival(701L, "벚꽃 축제", TODAY.minusDays(1), TODAY.plusDays(9)),
            festival(702L, "미정 매화 축제", TODAY.plusDays(5), null, isDateConfirmed = false),
            festival(703L, "미정 철쭉 축제", TODAY.minusDays(1), TODAY.plusDays(2), isDateConfirmed = false),
            festival(704L, "수국 축제", TODAY.plusDays(3), TODAY.plusDays(5)),
        )
        `when`(festivalRepository.findExploreCandidates(TODAY, TODAY.plusDays(14), null, FestivalExposure.PUBLIC, festivalPageable)).thenReturn(festivals)
        `when`(curationQueryService.cards(curationPageable)).thenReturn(PageImpl(emptyList()))

        val list = service.festivals(null, TODAY).items
        assertThat(list.map { it.festivalId }).containsExactly(701L, 704L, 703L, 702L)
        assertThat(list.map { it.isDateConfirmed }).containsExactly(true, true, false, false)
        assertThat(service.explore(null, null, TODAY).festivals.map { it.festivalId }).containsExactly(701L, 704L)
    }

    @Test
    fun `축제 목록은 상세와 같은 phase 판정과 발행 hero 이미지를 사용한다`() {
        val festival = festival(
            701L,
            "진해 군항제",
            TODAY.minusDays(2),
            TODAY.plusDays(4),
            roadAddress = "경상남도 창원시 진해구 통신동",
        )
        val editorial = FestivalEditorial(
            festivalId = 701L,
            heroImageUrl = "https://img/hero.jpg",
            status = FestivalEditorialStatus.PUBLISHED,
        )
        `when`(festivalRepository.findExploreCandidates(TODAY, TODAY.plusDays(14), null, FestivalExposure.PUBLIC, festivalPageable)).thenReturn(listOf(festival))
        `when`(
            festivalEditorialRepository.findByFestivalIdInAndStatus(
                listOf(701L),
                FestivalEditorialStatus.PUBLISHED,
            ),
        ).thenReturn(listOf(editorial))
        doReturn("https://img/hero.jpg").`when`(objectKeyUrlResolver).resolve("https://img/hero.jpg")

        val response = service.festivals(category = null, today = TODAY).items.single()

        assertThat(response.phase).isEqualTo(FestivalPhase.ENDING_SOON)
        assertThat(response.thumbnailUrl).isEqualTo("https://img/hero.jpg")
    }

    @Test
    fun `카테고리 필터는 지정 파인더와 같은 꽃축제 카테고리에 적용한다`() {
        stubFestivalAndCuration(
            festivals = listOf(
                festival(701L, "진해 군항제", TODAY.minusDays(1), TODAY.plusDays(1)),
                festival(702L, "광양 매화 축제", TODAY.minusDays(1), TODAY.plusDays(2)),
            ),
            category = BloomCategory.CHERRY,
        )
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(BASE_DATE)
        `when`(
            seasonalBloomEstimateRepository.findAttractionIdsByBaseDateAndStatusAndBloomCategory(
                BASE_DATE,
                BloomStatus.PEAK,
                BloomCategory.CHERRY,
                peakPageable,
            ),
        ).thenReturn(PageImpl(emptyList(), peakPageable, 0))
        `when`(
            seasonalBloomEstimateRepository.findAttractionIdsByBaseDateAndStatusAndBloomCategory(
                BASE_DATE,
                BloomStatus.STARTED,
                BloomCategory.CHERRY,
                nextWeekPageable,
            ),
        ).thenReturn(PageImpl(emptyList(), nextWeekPageable, 0))

        val response = service.explore(USER_ID, BloomCategory.CHERRY, TODAY)

        assertThat(response.festivals.map { it.festivalId }).containsExactly(701L)
        verify(seasonalBloomEstimateRepository, never()).findAttractionIdsByBaseDateAndStatus(
            BASE_DATE,
            BloomStatus.PEAK,
            peakPageable,
        )
    }

    @Test
    fun `전체 보기 페이지 요청을 정렬 없이 그대로 전달하고 원본 메타를 반환한다`() {
        val request = PageRequest(page = 2, size = 4)
        val pageable = request.toPageable()
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(BASE_DATE)
        `when`(
            seasonalBloomEstimateRepository.findAttractionIdsByBaseDateAndStatus(
                BASE_DATE,
                BloomStatus.STARTED,
                pageable,
            ),
        ).thenReturn(PageImpl(emptyList(), pageable, 13))

        val response = service.spots(USER_ID, ExploreSection.NEXT_WEEK, category = null, request)

        verify(seasonalBloomEstimateRepository).findAttractionIdsByBaseDateAndStatus(
            BASE_DATE,
            BloomStatus.STARTED,
            pageable,
        )
        assertThat(response.page).isEqualTo(2)
        assertThat(response.size).isEqualTo(4)
        assertThat(response.totalElements).isEqualTo(13)
        assertThat(response.totalPages).isEqualTo(4)
        assertThat(response.hasNext).isTrue()
    }

    private fun stubEmptyExplore() {
        `when`(bloomBaseDateResolver.currentBaseDate()).thenReturn(BASE_DATE)
        `when`(
            seasonalBloomEstimateRepository.findAttractionIdsByBaseDateAndStatus(
                BASE_DATE,
                BloomStatus.PEAK,
                peakPageable,
            ),
        ).thenReturn(PageImpl(emptyList(), peakPageable, 0))
        `when`(
            seasonalBloomEstimateRepository.findAttractionIdsByBaseDateAndStatus(
                BASE_DATE,
                BloomStatus.STARTED,
                nextWeekPageable,
            ),
        ).thenReturn(PageImpl(emptyList(), nextWeekPageable, 0))
        stubFestivalAndCuration()
    }

    private fun stubFestivalAndCuration(festivals: List<Festival> = emptyList(), category: BloomCategory? = null) {
        `when`(festivalRepository.findExploreCandidates(TODAY, TODAY.plusDays(14), category, FestivalExposure.PUBLIC, festivalPageable)).thenReturn(festivals)
        `when`(curationQueryService.cards(curationPageable)).thenReturn(PageImpl(emptyList()))
    }

    private fun estimate(
        attractionId: Long,
        category: BloomCategory,
        status: BloomStatus,
        confidence: Double = 0.9,
    ): SeasonalBloomEstimate = SeasonalBloomEstimate(
        attractionId = attractionId,
        bloomCategory = category,
        baseDate = BASE_DATE,
        status = status,
        confidence = confidence,
        chosenEstimator = Estimator.CALENDAR,
        peakStartDate = TODAY.plusDays(1),
        peakEndDate = TODAY.plusDays(6),
    )

    private fun attraction(
        id: Long,
        title: String,
        visible: Boolean = true,
        thumbnailImageUrl: String? = null,
    ): Attraction {
        val attraction = Attraction(
            tourApiContentId = "content-$id",
            title = title,
            addressMain = "서울특별시 종로구",
            longitude = 126.98,
            latitude = 37.55,
            primaryImageUrl = "https://img/$id.jpg",
            thumbnailImageUrl = thumbnailImageUrl,
            visible = visible,
        )
        ReflectionTestUtils.setField(attraction, "id", id)
        return attraction
    }

    private fun spot(id: Long, attractionId: Long, visible: Boolean = true): Spot {
        val spot = Spot(
            type = SpotType.ATTRACTION,
            attractionId = attractionId,
            name = "명소형 스팟 $id",
            latitude = 37.55,
            longitude = 126.98,
            visible = visible,
        )
        ReflectionTestUtils.setField(spot, "id", id)
        return spot
    }

    private fun festival(
        id: Long,
        name: String,
        startsOn: LocalDate,
        endsOn: LocalDate?,
        roadAddress: String? = null,
        landLotAddress: String? = null,
        kind: FestivalKind = FestivalKind.FESTIVAL,
        isDateConfirmed: Boolean = true,
    ): Festival {
        val classification = FestivalClassification.of(kind, name)
        val festival = Festival(
            name = name,
            venue = "축제장",
            startDate = startsOn.toString(),
            endDate = endsOn?.toString(),
            startsOn = startsOn,
            endsOn = endsOn,
            roadAddress = roadAddress,
            landLotAddress = landLotAddress,
            latitude = 35.15,
            longitude = 128.66,
            homepageUrl = "https://festival.example/$id",
            kind = kind,
            theme = classification.theme,
            bloomCategory = classification.bloomCategory,
            isDateConfirmed = isDateConfirmed,
        )
        ReflectionTestUtils.setField(festival, "id", id)
        return festival
    }

    @Test
    fun `지난 축제는 연도와 달을 빼면 최근 1년 안에서 가장 최근 연도와 달을 고른다`() {
        val windowFrom = TODAY.minusYears(1)
        val windowTo = TODAY.minusDays(1)
        val pageRequest = PageRequest(page = 0, size = 20)
        `when`(festivalRepository.findExploreEndedYears(windowFrom, windowTo, FestivalExposure.PUBLIC)).thenReturn(listOf(2026, 2025))
        `when`(festivalRepository.findExploreEndedMonths(LocalDate.of(2026, 1, 1), windowTo, FestivalExposure.PUBLIC)).thenReturn(listOf(3, 1))
        `when`(
            festivalRepository.findExploreEnded(LocalDate.of(2026, 3, 1), windowTo, FestivalExposure.PUBLIC, pageRequest.toPageable()),
        ).thenReturn(
            PageImpl(
                listOf(festival(951L, "제5회 광양 매화 축제", LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 20)).apply { seriesId = 31L }),
                pageRequest.toPageable(),
                1,
            ),
        )

        val past = service.pastFestivals(year = null, month = null, pageRequest = pageRequest, today = TODAY)

        assertThat(past.years).containsExactly(2026, 2025)
        assertThat(past.months).containsExactly(3, 1)
        assertThat(past.year).isEqualTo(2026)
        assertThat(past.month).isEqualTo(3)
        assertThat(past.items.totalElements).isEqualTo(1)
        val item = past.items.content.single()
        assertThat(item.festivalId).isEqualTo(951L)
        assertThat(item.phase).isEqualTo(FestivalPhase.ENDED)
        assertThat(item.festivalSeriesId).isEqualTo(31L)
        assertThat(item.displayName).isEqualTo("매화")
    }

    @Test
    fun `지난 축제의 연도와 달을 고르면 1년 범위로 잘라서 조회한다`() {
        val pageRequest = PageRequest(page = 1, size = 20)
        `when`(festivalRepository.findExploreEndedYears(TODAY.minusYears(1), TODAY.minusDays(1), FestivalExposure.PUBLIC)).thenReturn(listOf(2026, 2025))
        `when`(festivalRepository.findExploreEndedMonths(TODAY.minusYears(1), LocalDate.of(2025, 12, 31), FestivalExposure.PUBLIC)).thenReturn(listOf(12, 4))
        `when`(
            festivalRepository.findExploreEnded(TODAY.minusYears(1), LocalDate.of(2025, 4, 30), FestivalExposure.PUBLIC, pageRequest.toPageable()),
        ).thenReturn(PageImpl(emptyList(), pageRequest.toPageable(), 0))

        val past = service.pastFestivals(year = 2025, month = 4, pageRequest = pageRequest, today = TODAY)

        assertThat(past.months).containsExactly(12, 4)
        assertThat(past.year).isEqualTo(2025)
        assertThat(past.month).isEqualTo(4)
        verify(festivalRepository).findExploreEnded(TODAY.minusYears(1), LocalDate.of(2025, 4, 30), FestivalExposure.PUBLIC, pageRequest.toPageable())
    }

    @Test
    fun `지난 축제에서 달만 고르면 1년 안의 가장 최근 그 달을 조회한다`() {
        val pageRequest = PageRequest(page = 0, size = 20)
        `when`(festivalRepository.findExploreEndedYears(TODAY.minusYears(1), TODAY.minusDays(1), FestivalExposure.PUBLIC)).thenReturn(listOf(2026, 2025))
        `when`(festivalRepository.findExploreEndedMonths(TODAY.minusYears(1), LocalDate.of(2025, 12, 31), FestivalExposure.PUBLIC)).thenReturn(listOf(11))
        `when`(
            festivalRepository.findExploreEnded(LocalDate.of(2025, 11, 1), LocalDate.of(2025, 11, 30), FestivalExposure.PUBLIC, pageRequest.toPageable()),
        ).thenReturn(PageImpl(emptyList(), pageRequest.toPageable(), 0))

        val past = service.pastFestivals(year = null, month = 11, pageRequest = pageRequest, today = TODAY)

        assertThat(past.year).isEqualTo(2025)
        assertThat(past.month).isEqualTo(11)
        verify(festivalRepository).findExploreEnded(LocalDate.of(2025, 11, 1), LocalDate.of(2025, 11, 30), FestivalExposure.PUBLIC, pageRequest.toPageable())
    }

    @Test
    fun `종료일이 없는 트리는 진행 중으로 목록에 남되 다른 진행 중 축제 뒤에 온다`() {
        val festivals = listOf(
            festival(701L, "종료 미정 트리", TODAY.minusDays(20), null, kind = FestivalKind.TREE),
            festival(702L, "벚꽃 하루 축제", TODAY.minusDays(1), null),
            festival(703L, "벚꽃 축제", TODAY.minusDays(1), TODAY.plusDays(10)),
            festival(704L, "수국 축제", TODAY.plusDays(3), TODAY.plusDays(5)),
        )
        stubFestivalAndCuration(festivals)

        val items = service.festivals(null, TODAY).items

        assertThat(items.map { it.festivalId }).containsExactly(703L, 701L, 704L)
        assertThat(items[1].phase).isEqualTo(FestivalPhase.ONGOING)
        assertThat(items[1].endsInDays).isNull()
    }

    @Test
    fun `탐색 홈은 날짜 미정 행사를 빼되 종료일만 미정인 트리는 확정 축제 뒤에 넣는다`() {
        val tree = festival(701L, "종료 미정 트리", TODAY.minusDays(20), null, kind = FestivalKind.TREE)
            .apply { isDateConfirmed = false }
        val unconfirmed = festival(702L, "벚꽃 축제", TODAY.minusDays(1), TODAY.plusDays(3)).apply { isDateConfirmed = false }
        val upcoming = festival(703L, "수국 축제", TODAY.plusDays(3), TODAY.plusDays(5))
        stubFestivalAndCuration(listOf(tree, unconfirmed, upcoming))

        val home = service.explore(null, null, TODAY).festivals

        assertThat(home.map { it.festivalId }).containsExactly(703L, 701L)
        assertThat(home.last().phase).isEqualTo(FestivalPhase.ONGOING)
    }

    @Test
    fun `1년 범위 밖의 달이나 끝난 축제가 없으면 빈 목록을 준다`() {
        val pageRequest = PageRequest(page = 0, size = 20)
        `when`(festivalRepository.findExploreEndedYears(TODAY.minusYears(1), TODAY.minusDays(1), FestivalExposure.PUBLIC)).thenReturn(emptyList())

        val none = service.pastFestivals(year = null, month = null, pageRequest = pageRequest, today = TODAY)
        val outOfWindow = service.pastFestivals(year = 2024, month = 5, pageRequest = pageRequest, today = TODAY)

        assertThat(none.years).isEmpty()
        assertThat(none.year).isNull()
        assertThat(none.month).isNull()
        assertThat(none.items.content).isEmpty()
        assertThat(outOfWindow.months).isEmpty()
        assertThat(outOfWindow.items.content).isEmpty()
        assertThat(mockingDetails(festivalRepository).invocations.map { it.method.name }).doesNotContain("findExploreEnded")
    }

    private fun curationCard(): CurationCardResponse = CurationCardResponse(
        id = 901L,
        weekLabel = "4월 1주차 · 4/1~4/7",
        weekStartDate = TODAY,
        weekEndDate = TODAY.plusDays(6),
        title = "이번 주말 어디로 갈까요?",
        subtitle = "벚꽃이 가장 예쁜 세 곳",
        heroImageUrl = "https://img/curation.jpg",
    )

    companion object {
        private const val USER_ID = 42L
        private val TODAY = LocalDate.of(2026, 4, 1)
        private val BASE_DATE = LocalDate.of(2026, 3, 31)
    }
}
