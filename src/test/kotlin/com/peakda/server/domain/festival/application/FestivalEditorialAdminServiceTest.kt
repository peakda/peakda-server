package com.peakda.server.domain.festival.application

import com.peakda.server.common.storage.ObjectKeyUrlResolver
import com.peakda.server.domain.admin.application.AdminAuditRecorder
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalEditorial
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalHighlight
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.entity.FestivalSource
import com.peakda.server.domain.festival.exception.FestivalEditorialNotFoundException
import com.peakda.server.domain.festival.exception.FestivalEditorialNotPublishedException
import com.peakda.server.domain.festival.exception.FestivalManagedAsLandmarkException
import com.peakda.server.domain.festival.exception.FestivalNotFoundException
import com.peakda.server.domain.festival.repository.FestivalEditorialRepository
import com.peakda.server.domain.festival.repository.FestivalHighlightRepository
import com.peakda.server.domain.festival.repository.FestivalRepository
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.inOrder
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.test.util.ReflectionTestUtils
import java.time.Instant
import java.util.Optional
import java.time.LocalDate

class FestivalEditorialAdminServiceTest {

    private val festivalRepository = mock(FestivalRepository::class.java)
    private val festivalEditorialRepository = mock(FestivalEditorialRepository::class.java)
    private val festivalHighlightRepository = mock(FestivalHighlightRepository::class.java)
    private val adminAuditRecorder = mock(AdminAuditRecorder::class.java)
    private val objectKeyUrlResolver = mock(ObjectKeyUrlResolver::class.java)
    private val service = FestivalEditorialAdminService(
        festivalRepository,
        festivalEditorialRepository,
        festivalHighlightRepository,
        adminAuditRecorder,
        objectKeyUrlResolver,
        FestivalDetailProperties(endingSoonDays = 7),
    )

    @Test
    fun `목록은 축제 페이지 id들로 에디토리얼을 한 번에 조회해 조립한다`() {
        val first = festival(FESTIVAL_ID, "태백 해바라기축제")
        val second = festival(102L, "양평 해바라기축제")
        val pageable = PageRequest.of(0, 10)
        val pinnedAt = Instant.parse("2026-10-27T01:00:00Z")
        val editorial = editorial(EDITORIAL_ID, FestivalEditorialStatus.PUBLISHED, pinnedAt = pinnedAt)
        `when`(festivalRepository.findAdminFestivals("해바라기", null, pageable))
            .thenReturn(PageImpl(listOf(first, second), pageable, 2))
        `when`(festivalEditorialRepository.findByFestivalIdIn(listOf(FESTIVAL_ID, 102L)))
            .thenReturn(listOf(editorial))

        val response = service.list(" 해바라기 ", kind = null, today = STARTS_ON, pageable = pageable)

        assertThat(response.content.map { it.id }).containsExactly(FESTIVAL_ID, 102L)
        assertThat(response.content.map { it.hasEditorial }).containsExactly(true, false)
        assertThat(response.content.first().editorialStatus).isEqualTo(FestivalEditorialStatus.PUBLISHED)
        assertThat(response.content.map { it.pinnedAt }).containsExactly(pinnedAt, null)
        verify(festivalEditorialRepository, times(1)).findByFestivalIdIn(listOf(FESTIVAL_ID, 102L))
    }

    @Test
    fun `종류를 주면 해당 종류만 조회하고 출처·종류·오늘 기준 단계를 함께 내려준다`() {
        val tree = festival(FESTIVAL_ID, "크리스마스 트리", source = FestivalSource.MANUAL, kind = FestivalKind.TREE)
        val pageable = PageRequest.of(0, 10)
        `when`(festivalRepository.findAdminFestivals(null, FestivalKind.TREE, pageable))
            .thenReturn(PageImpl(listOf(tree), pageable, 1))
        `when`(festivalEditorialRepository.findByFestivalIdIn(listOf(FESTIVAL_ID))).thenReturn(emptyList())

        val response = service.list(" ", kind = FestivalKind.TREE, today = ENDS_ON.minusDays(7), pageable = pageable)

        val item = response.content.single()
        assertThat(item.source).isEqualTo(FestivalSource.MANUAL)
        assertThat(item.kind).isEqualTo(FestivalKind.TREE)
        assertThat(item.phase).isEqualTo(FestivalPhase.ENDING_SOON)
    }

    @Test
    fun `일출 명소 종류 필터를 저장소에 전달한다`() {
        val sunrise = festival(FESTIVAL_ID, "정동진 일출 명소", source = FestivalSource.MANUAL, kind = FestivalKind.SUNRISE)
        val pageable = PageRequest.of(0, 10)
        `when`(festivalRepository.findAdminFestivals(null, FestivalKind.SUNRISE, pageable))
            .thenReturn(PageImpl(listOf(sunrise), pageable, 1))
        `when`(festivalEditorialRepository.findByFestivalIdIn(listOf(FESTIVAL_ID))).thenReturn(emptyList())

        val response = service.list(" ", kind = FestivalKind.SUNRISE, today = STARTS_ON, pageable = pageable)

        assertThat(response.content.single().kind).isEqualTo(FestivalKind.SUNRISE)
        verify(festivalRepository).findAdminFestivals(null, FestivalKind.SUNRISE, pageable)
    }

    @Test
    fun `관리자 에디토리얼 조회는 원본 키와 미리보기 URL을 함께 반환한다`() {
        val pinnedAt = Instant.parse("2026-10-27T01:00:00Z")
        val persisted = editorial(EDITORIAL_ID, FestivalEditorialStatus.PUBLISHED, heroImageKey = "curations/hero.webp", pinnedAt = pinnedAt)
        `when`(festivalEditorialRepository.findByFestivalId(FESTIVAL_ID)).thenReturn(persisted)
        `when`(festivalHighlightRepository.findByFestivalEditorialIdOrderBySortOrderAsc(EDITORIAL_ID))
            .thenReturn(listOf(highlight(1, "꽃밭 트레킹 코스")))
        `when`(objectKeyUrlResolver.resolve("curations/hero.webp")).thenReturn("https://signed/hero.webp")

        val response = service.editorial(FESTIVAL_ID)

        assertThat(response.pinnedAt).isEqualTo(pinnedAt)
        assertThat(response.heroImageKey).isEqualTo("curations/hero.webp")
        assertThat(response.heroImagePreviewUrl).isEqualTo("https://signed/hero.webp")
        assertThat(response.highlights.map { it.title }).containsExactly("꽃밭 트레킹 코스")
    }

    @Test
    fun `같은 축제로 두 번 저장하면 새 행 없이 갱신하고 볼거리를 전량 교체한다`() {
        val persisted = editorial(EDITORIAL_ID, FestivalEditorialStatus.DRAFT, hook = "첫 훅")
        `when`(festivalRepository.findById(FESTIVAL_ID)).thenReturn(Optional.of(festival(FESTIVAL_ID, "태백 해바라기축제")))
        `when`(festivalEditorialRepository.findByFestivalId(FESTIVAL_ID)).thenReturn(null, persisted)
        `when`(festivalEditorialRepository.save(anyEditorial())).thenReturn(persisted)

        val firstId = service.upsert(ADMIN_ID, FESTIVAL_ID, command(hook = "첫 훅"))
        val secondId = service.upsert(ADMIN_ID, FESTIVAL_ID, command(hook = "수정 훅"))

        assertThat(firstId).isEqualTo(EDITORIAL_ID)
        assertThat(secondId).isEqualTo(EDITORIAL_ID)
        assertThat(persisted.hook).isEqualTo("수정 훅")
        verify(festivalEditorialRepository, times(1)).save(anyEditorial())
        verify(festivalHighlightRepository, times(2)).deleteByFestivalEditorialId(EDITORIAL_ID)
        verify(festivalHighlightRepository, times(2)).saveAll(anyHighlightIterable())
    }

    @Test
    fun `기존 에디토리얼을 다시 저장하면 본문이 같아도 수정 시각을 갱신한다`() {
        val previous = Instant.parse("2026-01-01T00:00:00Z")
        val persisted = editorial(EDITORIAL_ID, FestivalEditorialStatus.DRAFT)
        ReflectionTestUtils.setField(persisted, "updatedAt", previous)
        `when`(festivalRepository.findById(FESTIVAL_ID)).thenReturn(Optional.of(festival(FESTIVAL_ID, "태백 해바라기축제")))
        `when`(festivalEditorialRepository.findByFestivalId(FESTIVAL_ID)).thenReturn(persisted)

        service.upsert(ADMIN_ID, FESTIVAL_ID, command(hook = "훅"))

        assertThat(persisted.updatedAt).isAfter(previous)
    }

    @Test
    fun `볼거리 순서는 요청 배열 기준으로 1부터 서버가 부여한다`() {
        val persisted = editorial(EDITORIAL_ID, FestivalEditorialStatus.DRAFT)
        `when`(festivalRepository.findById(FESTIVAL_ID)).thenReturn(Optional.of(festival(FESTIVAL_ID, "태백 해바라기축제")))
        `when`(festivalEditorialRepository.findByFestivalId(FESTIVAL_ID)).thenReturn(persisted)
        val highlights = listOf(
            highlightCommand("셋째"),
            highlightCommand("첫째"),
            highlightCommand("둘째"),
        )

        service.upsert(ADMIN_ID, FESTIVAL_ID, command(highlights = highlights))

        val captor = highlightIterableCaptor()
        verify(festivalHighlightRepository).saveAll(captureHighlights(captor))
        val saved = captor.value.toList()
        assertThat(saved.map { it.sortOrder }).containsExactly(1, 2, 3)
        assertThat(saved.map { it.title }).containsExactly("셋째", "첫째", "둘째")
    }

    @Test
    fun `DRAFT에서 PUBLISHED로 바뀌면 발행 시각을 채운다`() {
        val persisted = editorial(EDITORIAL_ID, FestivalEditorialStatus.DRAFT)
        stubExisting(persisted)

        service.upsert(ADMIN_ID, FESTIVAL_ID, command(status = FestivalEditorialStatus.PUBLISHED))

        assertThat(persisted.publishedAt).isNotNull()
    }

    @Test
    fun `이미 발행된 에디토리얼은 기존 발행 시각을 유지한다`() {
        val publishedAt = Instant.parse("2026-07-25T00:00:00Z")
        val persisted = editorial(
            EDITORIAL_ID,
            FestivalEditorialStatus.PUBLISHED,
            publishedAt = publishedAt,
        )
        stubExisting(persisted)

        service.upsert(ADMIN_ID, FESTIVAL_ID, command(status = FestivalEditorialStatus.PUBLISHED))

        assertThat(persisted.publishedAt).isEqualTo(publishedAt)
    }

    @Test
    fun `PUBLISHED에서 DRAFT로 내리면 발행 시각을 비운다`() {
        val persisted = editorial(
            EDITORIAL_ID,
            FestivalEditorialStatus.PUBLISHED,
            publishedAt = Instant.parse("2026-07-25T00:00:00Z"),
        )
        stubExisting(persisted)

        service.upsert(ADMIN_ID, FESTIVAL_ID, command(status = FestivalEditorialStatus.DRAFT))

        assertThat(persisted.publishedAt).isNull()
    }

    @Test
    fun `없는 축제에 에디토리얼을 저장하면 찾을 수 없음 예외다`() {
        `when`(festivalRepository.findById(FESTIVAL_ID)).thenReturn(Optional.empty())

        assertThatThrownBy { service.upsert(ADMIN_ID, FESTIVAL_ID, command()) }
            .isInstanceOf(FestivalNotFoundException::class.java)
    }

    @Test
    fun `없는 에디토리얼을 삭제하면 찾을 수 없음 예외다`() {
        `when`(festivalEditorialRepository.findByFestivalId(FESTIVAL_ID)).thenReturn(null)

        assertThatThrownBy { service.delete(ADMIN_ID, FESTIVAL_ID) }
            .isInstanceOf(FestivalEditorialNotFoundException::class.java)
    }

    @Test
    fun `삭제는 볼거리를 먼저 지운 뒤 에디토리얼을 지운다`() {
        val persisted = editorial(EDITORIAL_ID, FestivalEditorialStatus.DRAFT)
        `when`(festivalEditorialRepository.findByFestivalId(FESTIVAL_ID)).thenReturn(persisted)

        service.delete(ADMIN_ID, FESTIVAL_ID)

        val order = inOrder(festivalHighlightRepository, festivalEditorialRepository)
        order.verify(festivalHighlightRepository).deleteByFestivalEditorialId(EDITORIAL_ID)
        order.verify(festivalEditorialRepository).delete(persisted)
    }

    @Test
    fun `발행된 에디토리얼을 고정하고 해제한다`() {
        val persisted = editorial(EDITORIAL_ID, FestivalEditorialStatus.PUBLISHED)
        `when`(festivalEditorialRepository.findByFestivalId(FESTIVAL_ID)).thenReturn(persisted)

        service.pin(ADMIN_ID, FESTIVAL_ID)
        assertThat(persisted.pinnedAt).isNotNull()

        service.unpin(ADMIN_ID, FESTIVAL_ID)
        assertThat(persisted.pinnedAt).isNull()
    }

    @Test
    fun `이미 고정된 에디토리얼을 다시 고정해도 고정 시각은 유지한다`() {
        val pinnedAt = Instant.parse("2026-07-25T00:00:00Z")
        val persisted = editorial(EDITORIAL_ID, FestivalEditorialStatus.PUBLISHED, pinnedAt = pinnedAt)
        `when`(festivalEditorialRepository.findByFestivalId(FESTIVAL_ID)).thenReturn(persisted)

        service.pin(ADMIN_ID, FESTIVAL_ID)

        assertThat(persisted.pinnedAt).isEqualTo(pinnedAt)
    }

    @Test
    fun `고정된 에디토리얼을 DRAFT로 내리면 고정을 해제한다`() {
        val persisted = editorial(
            EDITORIAL_ID,
            FestivalEditorialStatus.PUBLISHED,
            pinnedAt = Instant.parse("2026-07-25T00:00:00Z"),
        )
        stubExisting(persisted)

        service.upsert(ADMIN_ID, FESTIVAL_ID, command(status = FestivalEditorialStatus.DRAFT))

        assertThat(persisted.pinnedAt).isNull()
    }

    @Test
    fun `발행되지 않은 에디토리얼은 고정할 수 없다`() {
        val persisted = editorial(EDITORIAL_ID, FestivalEditorialStatus.DRAFT)
        `when`(festivalEditorialRepository.findByFestivalId(FESTIVAL_ID)).thenReturn(persisted)

        assertThatThrownBy { service.pin(ADMIN_ID, FESTIVAL_ID) }
            .isInstanceOf(FestivalEditorialNotPublishedException::class.java)
    }

    @Test
    fun `트리·일출 명소의 에디토리얼은 축제 관리에서 저장·삭제할 수 없다`() {
        val tree = festival(FESTIVAL_ID, "크리스마스 트리", source = FestivalSource.MANUAL, kind = FestivalKind.TREE)
        `when`(festivalRepository.findById(FESTIVAL_ID)).thenReturn(Optional.of(tree))

        assertThatThrownBy { service.upsert(ADMIN_ID, FESTIVAL_ID, command()) }
            .isInstanceOf(FestivalManagedAsLandmarkException::class.java)
        assertThatThrownBy { service.delete(ADMIN_ID, FESTIVAL_ID) }
            .isInstanceOf(FestivalManagedAsLandmarkException::class.java)
        verify(festivalEditorialRepository, never()).save(any())
    }

    private fun stubExisting(editorial: FestivalEditorial) {
        `when`(festivalRepository.findById(FESTIVAL_ID)).thenReturn(Optional.of(festival(FESTIVAL_ID, "태백 해바라기축제")))
        `when`(festivalEditorialRepository.findByFestivalId(FESTIVAL_ID)).thenReturn(editorial)
    }

    private fun command(
        hook: String = "국내 최대 규모의 해바라기 축제예요.",
        status: FestivalEditorialStatus = FestivalEditorialStatus.DRAFT,
        highlights: List<UpsertFestivalHighlightCommand> = listOf(highlightCommand("꽃밭 트레킹 코스")),
    ): UpsertFestivalEditorialCommand = UpsertFestivalEditorialCommand(
        hook = hook,
        periodNote = "2026년 일정은 출발 전 재확인",
        placeNote = "해발 800m · 서울에서 약 2시간 40분",
        admissionFee = "성인 7,000원 · 청소년 5,000원",
        admissionFeeNote = "어린이(초등 이하) 3,000원",
        operatingHours = "09:00 ~ 18:00",
        operatingHoursNote = "입장 마감 17:30",
        caution = "고산지대 날씨 급변 · 겉옷 필수",
        cautionNote = "오전 방문 권장 (오후 역광)",
        directionsTransit = "서울 → KTX 태백역 (약 2시간) → 택시 15분",
        directionsCar = "서울 → 영동고속도로 → 태백",
        heroImageKey = "https://img/hero.jpg",
        status = status,
        highlights = highlights,
    )

    private fun highlightCommand(title: String): UpsertFestivalHighlightCommand =
        UpsertFestivalHighlightCommand(
            title = title,
            body = "볼거리 설명",
        )

    private fun editorial(
        id: Long,
        status: FestivalEditorialStatus,
        hook: String = "훅",
        heroImageKey: String? = null,
        publishedAt: Instant? = null,
        pinnedAt: Instant? = null,
    ): FestivalEditorial {
        val editorial = FestivalEditorial(
            festivalId = FESTIVAL_ID,
            hook = hook,
            heroImageUrl = heroImageKey,
            status = status,
            publishedAt = publishedAt,
            pinnedAt = pinnedAt,
        )
        ReflectionTestUtils.setField(editorial, "id", id)
        return editorial
    }

    private fun festival(
        id: Long,
        name: String,
        source: FestivalSource = FestivalSource.PUBLIC_DATA,
        kind: FestivalKind = FestivalKind.FESTIVAL,
    ): Festival {
        val festival = Festival(
            name = name,
            venue = "구와우마을",
            startDate = "20260718",
            endDate = "20260817",
            startsOn = STARTS_ON,
            endsOn = ENDS_ON,
            source = source,
            kind = kind,
        )
        ReflectionTestUtils.setField(festival, "id", id)
        return festival
    }

    private fun highlight(sortOrder: Int, title: String): FestivalHighlight =
        FestivalHighlight(
            festivalEditorialId = EDITORIAL_ID,
            sortOrder = sortOrder,
            title = title,
            body = "볼거리 설명",
        )

    @Suppress("UNCHECKED_CAST")
    private fun highlightIterableCaptor(): ArgumentCaptor<Iterable<FestivalHighlight>> =
        ArgumentCaptor.forClass(Iterable::class.java) as ArgumentCaptor<Iterable<FestivalHighlight>>

    private fun captureHighlights(
        captor: ArgumentCaptor<Iterable<FestivalHighlight>>,
    ): Iterable<FestivalHighlight> = captor.capture() ?: emptyList()

    private fun anyEditorial(): FestivalEditorial =
        any(FestivalEditorial::class.java) ?: editorial(Long.MIN_VALUE, FestivalEditorialStatus.DRAFT)

    @Suppress("UNCHECKED_CAST")
    private fun anyHighlightIterable(): Iterable<FestivalHighlight> =
        any(Iterable::class.java) as? Iterable<FestivalHighlight> ?: emptyList()

    companion object {
        private const val ADMIN_ID = 7L
        private const val FESTIVAL_ID = 101L
        private const val EDITORIAL_ID = 201L
        private val STARTS_ON = LocalDate.of(2026, 7, 18)
        private val ENDS_ON = LocalDate.of(2026, 8, 17)
    }
}
