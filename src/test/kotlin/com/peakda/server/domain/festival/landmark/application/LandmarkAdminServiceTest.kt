package com.peakda.server.domain.festival.landmark.application

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalEditorial
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.entity.FestivalSource
import com.peakda.server.domain.festival.landmark.entity.LandmarkDateRuleType
import com.peakda.server.domain.festival.landmark.entity.LandmarkEndDateStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkLightingStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkParkingFee
import com.peakda.server.domain.festival.landmark.entity.LandmarkPlaceType
import com.peakda.server.domain.festival.landmark.entity.LandmarkPreDawnEntry
import com.peakda.server.domain.festival.landmark.entity.LandmarkSourceType
import com.peakda.server.domain.festival.landmark.entity.LandmarkStoreType
import com.peakda.server.domain.festival.landmark.entity.LandmarkUsageCondition
import com.peakda.server.domain.festival.landmark.exception.LandmarkInvalidException
import com.peakda.server.domain.festival.landmark.exception.LandmarkNotFoundException
import com.peakda.server.domain.festival.landmark.exception.LandmarkNotPublishableException
import com.peakda.server.domain.festival.landmark.presentation.request.SaveLandmarkRequest
import com.peakda.server.domain.festival.landmark.repository.LandmarkSourceRepository
import com.peakda.server.domain.festival.application.FestivalAdminService
import com.peakda.server.domain.festival.repository.FestivalEditorialRepository
import com.peakda.server.domain.festival.repository.FestivalRepository
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.Pageable
import org.springframework.transaction.annotation.Transactional
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@Transactional
class LandmarkAdminServiceTest : IntegrationTestSupport() {

    @Autowired lateinit var service: LandmarkAdminService
    @Autowired lateinit var festivalAdminService: FestivalAdminService
    @Autowired lateinit var festivalRepository: FestivalRepository
    @Autowired lateinit var editorialRepository: FestivalEditorialRepository
    @Autowired lateinit var sourceRepository: LandmarkSourceRepository
    @Autowired lateinit var entityManager: EntityManager

    @Test
    fun `일출 명소를 임시 저장하면 트리 칸은 버리고 폼 값을 그대로 돌려준다`() {
        val event = saveFestival("성산일출축제 LMK", FestivalKind.FESTIVAL)

        val id = service.create(ADMIN_ID, sunrise(eventFestivalIds = listOf(requireNotNull(event.id))), TODAY)
        flushAndClear()

        val detail = service.detail(id)
        assertThat(detail.kind).isEqualTo(FestivalKind.SUNRISE)
        assertThat(detail.status).isEqualTo(FestivalEditorialStatus.DRAFT)
        assertThat(detail.viewpointName).isEqualTo("정상 관람 구역")
        assertThat(detail.regionLabel).isEqualTo("제주 서귀포시")
        assertThat(detail.preDawnEntry).isEqualTo(LandmarkPreDawnEntry.UNKNOWN)
        assertThat(detail.placeType).isNull()
        assertThat(detail.lightingStatus).isNull()
        assertThat(detail.closedWeekdays).isEmpty()
        assertThat(detail.startsOn).isNull()
        assertThat(detail.intro).isEqualTo("분화구 능선과 바다가 함께 열려요.")
        assertThat(detail.operatingHours).isEqualTo("06:00~18:00")
        assertThat(detail.admissionFee).isEqualTo("성인 5,000원")
        assertThat(detail.tips.map { it.title }).containsExactly("정상까지 오를 시간부터 계산해요")
        assertThat(detail.checks.map { it.title }).containsExactly("새해 정상 개방은 따로 공지해요")
        assertThat(detail.photos.map { it.imageKey }).containsExactly("landmarks/a.webp", "landmarks/b.webp")
        assertThat(detail.dateRules.single().endsOn).isEqualTo(LocalDate.of(2027, 1, 1))
        assertThat(detail.events.map { it.festivalId }).containsExactly(event.id)
        assertThat(detail.sources.single().sourceType).isEqualTo(LandmarkSourceType.OFFICIAL)
        assertThat(detail.parkingFee).isEqualTo(LandmarkParkingFee.FREE)
        val festival = festivalRepository.findById(id).orElseThrow()
        assertThat(festival.source).isEqualTo(FestivalSource.MANUAL)
        assertThat(festival.startsOn).isEqualTo(TODAY)
        assertThat(festival.endsOn).isNull()
        assertThat(editorialRepository.findByFestivalId(id)?.heroImageUrl).isEqualTo("landmarks/a.webp")
    }

    @Test
    fun `트리는 매장일 때만 매장 칸을, 점등 확인일 때만 점등 시각을 저장한다`() {
        val id = service.create(
            ADMIN_ID,
            tree(
                placeType = LandmarkPlaceType.COMMERCIAL,
                lightingStatus = LandmarkLightingStatus.UNCONFIRMED,
            ),
            TODAY,
        )
        flushAndClear()

        val detail = service.detail(id)
        assertThat(detail.storeType).isNull()
        assertThat(detail.closedWeekdays).isEmpty()
        assertThat(detail.usageConditions).isEmpty()
        assertThat(detail.lightsOnAt).isNull()
        assertThat(detail.preDawnEntry).isNull()
        assertThat(detail.startsOn).isEqualTo(LocalDate.of(2026, 11, 20))

        service.update(ADMIN_ID, id, tree(), TODAY)
        flushAndClear()

        val store = service.detail(id)
        assertThat(store.storeType).isEqualTo(LandmarkStoreType.CAFE)
        assertThat(store.closedWeekdays).containsExactly(DayOfWeek.TUESDAY)
        assertThat(store.usageConditions).containsExactly(LandmarkUsageCondition.ORDER_REQUIRED)
        assertThat(store.lightsOnAt).isEqualTo(LocalTime.of(17, 0))
    }

    @Test
    fun `트리를 전시 시작일 없이 저장하거나 축제가 아닌 행사를 연결하면 거절한다`() {
        assertThatThrownBy { service.create(ADMIN_ID, tree().copy(startsOn = null), TODAY) }
            .isInstanceOf(LandmarkInvalidException::class.java)
        val otherTree = saveFestival("다른 트리 LMK", FestivalKind.TREE)
        assertThatThrownBy {
            service.create(ADMIN_ID, sunrise(eventFestivalIds = listOf(requireNotNull(otherTree.id))), TODAY)
        }.isInstanceOf(LandmarkInvalidException::class.java)
        assertThatThrownBy { service.create(ADMIN_ID, sunrise().copy(kind = FestivalKind.FESTIVAL), TODAY) }
            .isInstanceOf(LandmarkInvalidException::class.java)
    }

    @Test
    fun `공개 조건을 채워야 공개되고, 공개 중에는 조건을 깨는 저장을 막으며, 공개 중단은 임시 저장으로 되돌린다`() {
        val id = service.create(ADMIN_ID, sunrise().copy(sources = emptyList()), TODAY)
        assertThatThrownBy { service.publish(ADMIN_ID, id) }.isInstanceOf(LandmarkNotPublishableException::class.java)

        service.update(ADMIN_ID, id, sunrise(), TODAY)
        service.publish(ADMIN_ID, id)
        assertThat(editorialRepository.findByFestivalId(id)?.status).isEqualTo(FestivalEditorialStatus.PUBLISHED)
        assertThat(editorialRepository.findByFestivalId(id)?.publishedAt).isNotNull()

        assertThatThrownBy { service.update(ADMIN_ID, id, sunrise().copy(regionLabel = null), TODAY) }
            .isInstanceOf(LandmarkNotPublishableException::class.java)

        service.unpublish(ADMIN_ID, id)
        val editorial = editorialRepository.findByFestivalId(id)
        assertThat(editorial?.status).isEqualTo(FestivalEditorialStatus.DRAFT)
        assertThat(editorial?.publishedAt).isNull()
    }

    @Test
    fun `공개 조건이 비어 있던 공개 명소도 메모를 고칠 수 있고 기존 대표 사진은 그대로 둔다`() {
        val id = requireNotNull(saveFestival("기존 일출 LMK", FestivalKind.SUNRISE, FestivalSource.MANUAL, endsOn = LocalDate.of(2027, 1, 1)).id)
        editorialRepository.save(
            FestivalEditorial(
                festivalId = id,
                status = FestivalEditorialStatus.PUBLISHED,
                heroImageUrl = "curations/old/main.webp",
                placeNote = "정상까지 1.9km예요. · 사진: 홍길동",
                caution = "아이젠 필수",
            ),
        )
        flushAndClear()

        val before = service.detail(id)
        assertThat(before.placeNote).isEqualTo("정상까지 1.9km예요. · 사진: 홍길동")
        assertThat(before.photos.map { it.imageKey }).containsExactly("curations/old/main.webp")

        val command = sunrise(name = "기존 일출 LMK").copy(
            regionLabel = null,
            sources = emptyList(),
            photoKeys = before.photos.map { it.imageKey },
            notes = SaveLandmarkNotesCommand(placeNote = "정상까지 1.9km예요."),
        )
        service.update(ADMIN_ID, id, command, TODAY)
        flushAndClear()

        val after = service.detail(id)
        assertThat(after.status).isEqualTo(FestivalEditorialStatus.PUBLISHED)
        assertThat(after.placeNote).isEqualTo("정상까지 1.9km예요.")
        assertThat(after.caution).isEqualTo("아이젠 필수")
        assertThat(editorialRepository.findByFestivalId(id)?.heroImageUrl).isEqualTo("curations/old/main.webp")
        assertThat(festivalRepository.findById(id).orElseThrow().startsOn).isEqualTo(LocalDate.of(2026, 12, 31))
        assertThat(festivalRepository.findById(id).orElseThrow().endsOn).isEqualTo(LocalDate.of(2027, 1, 1))

        service.update(ADMIN_ID, id, command.copy(notes = SaveLandmarkNotesCommand(placeNote = "", caution = "")), TODAY)
        flushAndClear()

        assertThat(service.detail(id).placeNote).isNull()
        assertThat(service.detail(id).caution).isNull()
    }

    @Test
    fun `기존 공개 트리는 장소 유형이 비어 있어도 저장되고 전시 기간이 유지되며, 일출로 바꾸면 종료일을 지운다`() {
        val endsOn = LocalDate.of(2027, 1, 4)
        val id = requireNotNull(saveFestival("기존 트리 LMK", FestivalKind.TREE, FestivalSource.MANUAL, endsOn = endsOn).id)
        editorialRepository.save(FestivalEditorial(festivalId = id, status = FestivalEditorialStatus.PUBLISHED))
        flushAndClear()

        val command = tree(name = "기존 트리 LMK", endsOn = endsOn)
            .copy(startsOn = LocalDate.of(2026, 12, 31), placeType = null, regionLabel = null, sources = emptyList())
        service.update(ADMIN_ID, id, command, TODAY)
        flushAndClear()

        val saved = festivalRepository.findById(id).orElseThrow()
        assertThat(saved.startsOn).isEqualTo(LocalDate.of(2026, 12, 31))
        assertThat(saved.endsOn).isEqualTo(endsOn)
        assertThat(saved.isDateConfirmed).isTrue()

        service.update(ADMIN_ID, id, sunrise(name = "기존 트리 LMK").copy(regionLabel = null), TODAY)
        flushAndClear()

        assertThat(festivalRepository.findById(id).orElseThrow().endsOn).isNull()
    }

    @Test
    fun `저장 요청의 메모는 없으면 유지, 공백이면 지움으로 넘긴다`() {
        val notes = SaveLandmarkRequest(
            kind = FestivalKind.SUNRISE,
            name = "이름",
            viewpointName = "정상",
            placeNote = "  ",
            caution = " 미끄러워요 ",
        ).toCommand().notes

        assertThat(notes).isEqualTo(SaveLandmarkNotesCommand(placeNote = "", caution = "미끄러워요"))
    }

    @Test
    fun `점등 확인 트리는 점등·소등 시각이, 확정 종료일은 종료일이 있어야 공개된다`() {
        val id = service.create(ADMIN_ID, tree().copy(lightsOffAt = null), TODAY)
        assertThatThrownBy { service.publish(ADMIN_ID, id) }.isInstanceOf(LandmarkNotPublishableException::class.java)

        service.update(ADMIN_ID, id, tree().copy(endsOn = null), TODAY)
        assertThatThrownBy { service.publish(ADMIN_ID, id) }.isInstanceOf(LandmarkNotPublishableException::class.java)

        service.update(ADMIN_ID, id, tree(), TODAY)
        service.publish(ADMIN_ID, id)
        assertThat(editorialRepository.findByFestivalId(id)?.status).isEqualTo(FestivalEditorialStatus.PUBLISHED)
    }

    @Test
    fun `목록은 재확인 필요와 종료 임박을 같은 기준으로 거르고 건수를 센다`() {
        val before = service.counts(TODAY)
        val fresh = service.create(ADMIN_ID, tree(name = "신선 트리 LMK", endsOn = TODAY.plusDays(40)), TODAY)
        val stale = service.create(
            ADMIN_ID,
            tree(name = "오래된 트리 LMK", endsOn = TODAY.plusDays(40), verifiedOn = TODAY.minusDays(31)),
            TODAY,
        )
        val ending = service.create(ADMIN_ID, tree(name = "끝나는 트리 LMK", endsOn = TODAY.plusDays(14)), TODAY)
        val undecided = service.create(
            ADMIN_ID,
            tree(name = "미정 트리 LMK", endsOn = null, endDateStatus = LandmarkEndDateStatus.UNDECIDED),
            TODAY,
        )
        val ended = service.create(
            ADMIN_ID,
            tree(name = "끝난 트리 LMK", startsOn = TODAY.minusDays(60), endsOn = TODAY.minusDays(1), verifiedOn = TODAY.minusDays(90)),
            TODAY,
        )
        val sunrise = service.create(ADMIN_ID, sunrise(name = "확인 없는 일출 LMK").copy(sources = emptyList()), TODAY)
        flushAndClear()

        val recheck = listIds(LandmarkAdminFilter.RECHECK)
        assertThat(recheck).contains(stale, undecided, sunrise).doesNotContain(fresh, ending, ended)
        val endingSoon = listIds(LandmarkAdminFilter.ENDING_SOON)
        assertThat(endingSoon).contains(ending).doesNotContain(fresh, stale, undecided, ended, sunrise)

        val all = service.list("LMK", null, null, null, TODAY, Pageable.unpaged()).content.associateBy { it.festivalId }
        assertThat(all.filterValues { it.needsRecheck }.keys).containsExactlyInAnyOrder(stale, undecided, sunrise)
        assertThat(all.getValue(ending).endsInDays).isEqualTo(14)
        assertThat(all.getValue(fresh).endsInDays).isNull()
        assertThat(all.getValue(sunrise).startsOn).isNull()

        val after = service.counts(TODAY)
        assertThat(after.recheck - before.recheck).isEqualTo(3)
        assertThat(after.endingSoon - before.endingSoon).isEqualTo(1)
    }

    @Test
    fun `목록은 종류·공개 상태·이름으로 거르고 트리·일출만 준다`() {
        val tree = service.create(ADMIN_ID, tree(name = "필터 트리 LMK"), TODAY)
        val sunrise = service.create(ADMIN_ID, sunrise(name = "필터 일출 LMK"), TODAY)
        service.publish(ADMIN_ID, sunrise)
        saveFestival("필터 축제 LMK", FestivalKind.FESTIVAL)
        flushAndClear()

        assertThat(ids("필터", null, null)).containsExactly(sunrise, tree)
        assertThat(ids("필터", FestivalKind.TREE, null)).containsExactly(tree)
        assertThat(ids("필터", null, FestivalEditorialStatus.PUBLISHED)).containsExactly(sunrise)
        assertThat(ids("필터", null, FestivalEditorialStatus.DRAFT)).containsExactly(tree)
        assertThatThrownBy { ids("필터", FestivalKind.FESTIVAL, null) }.isInstanceOf(LandmarkInvalidException::class.java)
    }

    @Test
    fun `200m 안에서 이름이 겹치는 명소만 중복 후보로 준다`() {
        val near = service.create(ADMIN_ID, sunrise(name = "성산 일출봉 LMKD"), TODAY)
        service.create(ADMIN_ID, sunrise(name = "광치기해변 LMKD").copy(latitude = LAT + 0.0005), TODAY)
        service.create(ADMIN_ID, sunrise(name = "성산일출봉 LMKD 먼곳").copy(latitude = LAT + 0.01), TODAY)
        flushAndClear()

        val duplicates = service.duplicates("성산일출봉 lmkd", LAT, LNG, excludeFestivalId = null)
        assertThat(duplicates.map { it.festivalId }).containsExactly(near)
        assertThat(service.duplicates("성산일출봉 LMKD", LAT, LNG, excludeFestivalId = near)).isEmpty()
    }

    @Test
    fun `축제를 지우면 명소 상세와 하위 목록도 함께 지운다`() {
        val id = service.create(ADMIN_ID, sunrise(), TODAY)
        flushAndClear()

        festivalAdminService.delete(ADMIN_ID, id)
        flushAndClear()

        assertThat(sourceRepository.findByFestivalIdOrderBySortOrderAsc(id)).isEmpty()
        assertThatThrownBy { service.detail(id) }.isInstanceOf(LandmarkNotFoundException::class.java)
    }

    @Test
    fun `축제 종류 행은 명소 API 로 조회할 수 없다`() {
        val festival = saveFestival("그냥 축제 LMK", FestivalKind.FESTIVAL)
        assertThatThrownBy { service.detail(requireNotNull(festival.id)) }.isInstanceOf(LandmarkNotFoundException::class.java)
    }

    private fun listIds(filter: LandmarkAdminFilter): List<Long> =
        service.list("LMK", null, null, filter, TODAY, Pageable.unpaged()).content.map { it.festivalId }

    private fun ids(query: String, kind: FestivalKind?, status: FestivalEditorialStatus?): List<Long> =
        service.list(query, kind, status, null, TODAY, Pageable.unpaged()).content.map { it.festivalId }

    private fun saveFestival(
        name: String,
        kind: FestivalKind,
        source: FestivalSource = FestivalSource.PUBLIC_DATA,
        endsOn: LocalDate? = null,
    ): Festival =
        festivalRepository.saveAndFlush(
            Festival(
                name = name,
                venue = "광장",
                startDate = "2026-12-31",
                startsOn = LocalDate.of(2026, 12, 31),
                endsOn = endsOn,
                kind = kind,
                source = source,
            ),
        )

    private fun flushAndClear() {
        entityManager.flush()
        entityManager.clear()
    }

    private fun sunrise(name: String = "성산일출봉 LMK", eventFestivalIds: List<Long> = emptyList()) = SaveLandmarkCommand(
        kind = FestivalKind.SUNRISE,
        name = name,
        viewpointName = "정상 관람 구역",
        regionLabel = "제주 서귀포시",
        roadAddress = "제주 서귀포시 성산읍 일출로 284-12",
        latitude = LAT,
        longitude = LNG,
        tourApiContentId = "126439",
        preDawnEntry = null,
        placeType = LandmarkPlaceType.STORE,
        storeType = LandmarkStoreType.CAFE,
        startsOn = LocalDate.of(2026, 1, 1),
        endsOn = null,
        endDateStatus = LandmarkEndDateStatus.CONFIRMED,
        lightingStatus = LandmarkLightingStatus.CONFIRMED,
        lightsOnAt = LocalTime.of(17, 0),
        lightsOffAt = LocalTime.of(23, 0),
        lightingNote = "금·토 23:00까지",
        operatingHours = "06:00~18:00",
        closedWeekdays = setOf(DayOfWeek.MONDAY),
        closedDaysNote = "매월 첫 월요일",
        freeAdmission = false,
        admissionFee = "성인 5,000원",
        usageConditions = setOf(LandmarkUsageCondition.FREE_VIEWING),
        intro = "분화구 능선과 바다가 함께 열려요.",
        tips = listOf(SaveLandmarkTextItemCommand("정상까지 오를 시간부터 계산해요", "계단 30~40분")),
        checks = listOf(SaveLandmarkTextItemCommand("새해 정상 개방은 따로 공지해요", "입장 조건이 달라져요")),
        photoKeys = listOf("landmarks/a.webp", "landmarks/b.webp"),
        photoCredit = "ⓒ 비짓제주",
        parkingName = "성산일출봉 공용주차장",
        parkingAddress = "일출로 284-12 일대",
        parkingFee = LandmarkParkingFee.FREE,
        parkingNote = null,
        transit = "성산일출봉 입구 정류장 하차",
        dateRules = listOf(
            SaveLandmarkDateRuleCommand(
                LocalDate.of(2027, 1, 1),
                LocalDate.of(2027, 1, 1),
                LandmarkDateRuleType.RESERVATION_REQUIRED,
                "신청 확정자만 일출 등반",
                "광치기해변",
            ),
        ),
        eventFestivalIds = eventFestivalIds,
        sources = listOf(source(TODAY)),
    )

    private fun tree(
        name: String = "트리하우스 베이커리 LMK",
        placeType: LandmarkPlaceType = LandmarkPlaceType.STORE,
        lightingStatus: LandmarkLightingStatus = LandmarkLightingStatus.CONFIRMED,
        startsOn: LocalDate? = LocalDate.of(2026, 11, 20),
        endsOn: LocalDate? = LocalDate.of(2027, 1, 4),
        endDateStatus: LandmarkEndDateStatus = LandmarkEndDateStatus.CONFIRMED,
        verifiedOn: LocalDate = TODAY,
    ) = sunrise(name = name).copy(
        kind = FestivalKind.TREE,
        viewpointName = "1층 홀",
        preDawnEntry = LandmarkPreDawnEntry.ALLOWED,
        placeType = placeType,
        storeType = LandmarkStoreType.CAFE,
        startsOn = startsOn,
        endsOn = endsOn,
        endDateStatus = endDateStatus,
        lightingStatus = lightingStatus,
        closedWeekdays = setOf(DayOfWeek.TUESDAY),
        usageConditions = setOf(LandmarkUsageCondition.ORDER_REQUIRED),
        sources = listOf(source(verifiedOn)),
    )

    private fun source(verifiedOn: LocalDate) =
        SaveLandmarkSourceCommand("공식 안내", "https://example.com/landmark", LandmarkSourceType.OFFICIAL, verifiedOn)

    companion object {
        private const val ADMIN_ID = 1L
        private const val LAT = 33.4581
        private const val LNG = 126.9425
        private val TODAY: LocalDate = LocalDate.of(2026, 12, 19)
    }
}
