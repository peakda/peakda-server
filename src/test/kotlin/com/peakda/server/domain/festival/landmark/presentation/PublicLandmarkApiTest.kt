package com.peakda.server.domain.festival.landmark.presentation

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.application.LandmarkAdminService
import com.peakda.server.domain.festival.landmark.application.SaveLandmarkCommand
import com.peakda.server.domain.festival.landmark.application.SaveLandmarkDateRuleCommand
import com.peakda.server.domain.festival.landmark.application.SaveLandmarkSourceCommand
import com.peakda.server.domain.festival.landmark.application.SaveLandmarkTextItemCommand
import com.peakda.server.domain.festival.landmark.entity.LandmarkDateRuleType
import com.peakda.server.domain.festival.landmark.entity.LandmarkEndDateStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkLightingStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkParkingFee
import com.peakda.server.domain.festival.landmark.entity.LandmarkPlaceType
import com.peakda.server.domain.festival.landmark.entity.LandmarkSourceType
import com.peakda.server.domain.festival.landmark.entity.LandmarkStoreType
import com.peakda.server.domain.festival.landmark.entity.LandmarkUsageCondition
import com.peakda.server.domain.festival.repository.FestivalRepository
import jakarta.persistence.EntityManager
import org.hamcrest.Matchers.contains
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.hasItem
import org.hamcrest.Matchers.not
import org.hamcrest.Matchers.nullValue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActions
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.context.WebApplicationContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** 관리자가 저장·공개한 명소가 앱 공개 API에 어떻게 보이는지 본다. */
@Transactional
class PublicLandmarkApiTest : IntegrationTestSupport() {

    @Autowired lateinit var context: WebApplicationContext
    @Autowired lateinit var adminService: LandmarkAdminService
    @Autowired lateinit var festivalRepository: FestivalRepository
    @Autowired lateinit var entityManager: EntityManager

    private lateinit var mvc: MockMvc

    @BeforeEach
    fun setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build()
    }

    @Test
    fun `임시 저장한 명소는 공개 API에서 빠지고 공개하면 보이고 공개를 취소하면 다시 빠진다`() {
        listOf(sunrise(), tree()).forEach { command ->
            val id = adminService.create(ADMIN_ID, command, TODAY)
            flushAndClear()
            assertHidden(id, command.kind)

            adminService.publish(ADMIN_ID, id)
            flushAndClear()
            call("/api/festivals/$id").andExpect(status().isOk)
            call("/api/festivals/$id/timing").andExpect(status().isOk)
            call(MAP).andExpect(jsonPath("$.data.promotionalPins[*].id", hasItem("${command.kind}_$id")))
            call("/api/sitemap").andExpect(jsonPath("$.data.festivals[*].id", hasItem(id.toInt())))
            if (command.kind == FestivalKind.SUNRISE) {
                call("/api/sunrise/spots").andExpect(jsonPath("$.data.spots[*].id", hasItem(id.toInt())))
            } else {
                call("/api/explore/festivals").andExpect(jsonPath("$.data.items[*].festivalId", hasItem(id.toInt())))
            }

            adminService.unpublish(ADMIN_ID, id)
            flushAndClear()
            assertHidden(id, command.kind)
        }
    }

    @Test
    fun `상세의 명소 정보는 남은 날짜 예외와 30일 안의 행사만 담는다`() {
        val running = saveEvent("진행 중 행사 PLM", TODAY.minusDays(1), TODAY.plusDays(1))
        val soon = saveEvent("30일 뒤 행사 PLM", TODAY.plusDays(30), null)
        val far = saveEvent("31일 뒤 행사 PLM", TODAY.plusDays(31), TODAY.plusDays(32))
        val ended = saveEvent("끝난 행사 PLM", TODAY.minusDays(3), TODAY.minusDays(1))
        val id = adminService.create(
            ADMIN_ID,
            tree().copy(
                dateRules = listOf(
                    rule(TODAY.plusDays(5), "나중 예외"),
                    rule(TODAY.minusDays(1), "지난 예외"),
                    rule(TODAY, "오늘 예외"),
                ),
                eventFestivalIds = listOf(far, soon, ended, running),
            ),
            TODAY,
        )
        adminService.publish(ADMIN_ID, id)
        flushAndClear()

        call("/api/festivals/$id")
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.kind").value("TREE"))
            .andExpect(jsonPath("$.data.editorial.operatingHours").value("10:00~23:00"))
            .andExpect(jsonPath("$.data.landmark.regionLabel").value("제주 서귀포시"))
            .andExpect(jsonPath("$.data.landmark.placeType").value("STORE"))
            .andExpect(jsonPath("$.data.landmark.storeType").value("CAFE"))
            .andExpect(jsonPath("$.data.landmark.endDateStatus").value("CONFIRMED"))
            .andExpect(jsonPath("$.data.landmark.lightsOnAt").value("17:00:00"))
            .andExpect(jsonPath("$.data.landmark.closedWeekdays", contains("TUESDAY")))
            .andExpect(jsonPath("$.data.landmark.usageConditions", contains("ORDER_REQUIRED")))
            .andExpect(jsonPath("$.data.landmark.checks[0].title").value("주문 후 관람해요"))
            .andExpect(jsonPath("$.data.landmark.photoUrls[0]", containsString("landmarks/a.webp")))
            .andExpect(jsonPath("$.data.landmark.dateRules[*].content", contains("오늘 예외", "나중 예외")))
            .andExpect(jsonPath("$.data.landmark.events[*].festivalId", contains(soon.toInt(), running.toInt())))
            .andExpect(jsonPath("$.data.landmark.sources[0].sourceType").value("OFFICIAL"))
    }

    @Test
    fun `종료일을 정하지 않고 공개한 트리는 시작한 뒤에도 지도와 탐색 목록에 남고 상세 단계는 비운다`() {
        val id = adminService.create(ADMIN_ID, tree().copy(endsOn = null, endDateStatus = LandmarkEndDateStatus.UNDECIDED), TODAY)
        adminService.publish(ADMIN_ID, id)
        flushAndClear()

        call(MAP).andExpect(jsonPath("$.data.promotionalPins[*].id", hasItem("TREE_$id")))
        call("/api/explore/festivals").andExpect(jsonPath("$.data.items[*].festivalId", hasItem(id.toInt())))
        call("/api/explore").andExpect(jsonPath("$.data.festivals[*].festivalId", hasItem(id.toInt())))
        call("/api/festivals/$id")
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.phase").value(nullValue()))
            .andExpect(jsonPath("$.data.endsInDays").value(nullValue()))
            .andExpect(jsonPath("$.data.landmark.endDateStatus").value("UNDECIDED"))
    }

    @Test
    fun `일반 축제 상세는 그대로 보이고 명소 정보가 없으며 타이밍은 404다`() {
        val id = saveEvent("일반 축제 PLM", TODAY, TODAY.plusDays(1))
        flushAndClear()

        call("/api/festivals/$id")
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.festivalId").value(id))
            .andExpect(jsonPath("$.data.landmark").value(nullValue()))
        call("/api/festivals/$id/timing").andExpect(status().isNotFound)
    }

    @Test
    fun `타이밍은 고른 날짜로 답하고 잘못된 날짜는 400이다`() {
        val id = adminService.create(ADMIN_ID, sunrise(), TODAY)
        adminService.publish(ADMIN_ID, id)
        flushAndClear()
        val date = TODAY.plusDays(20)

        call("/api/festivals/$id/timing?date=$date")
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.kind").value("SUNRISE"))
            .andExpect(jsonPath("$.data.date").value(date.toString()))
            .andExpect(jsonPath("$.data.sunrise.sunriseAt").isNotEmpty)
            .andExpect(jsonPath("$.data.sunrise.dawnSkyAvailableFrom").value(TODAY.plusDays(10).toString()))
        call("/api/festivals/$id/timing?date=${TODAY.minusDays(1)}").andExpect(status().isBadRequest)
        call("/api/festivals/$id/timing?date=0101").andExpect(status().isBadRequest)
    }

    private fun assertHidden(id: Long, kind: FestivalKind) {
        call("/api/festivals/$id").andExpect(status().isNotFound)
        call("/api/festivals/$id/timing").andExpect(status().isNotFound)
        call(MAP).andExpect(status().isOk).andExpect(jsonPath("$.data.promotionalPins[*].id", not(hasItem("${kind}_$id"))))
        call("/api/sitemap").andExpect(status().isOk).andExpect(jsonPath("$.data.festivals[*].id", not(hasItem(id.toInt()))))
        call("/api/explore/festivals").andExpect(status().isOk)
            .andExpect(jsonPath("$.data.items[*].festivalId", not(hasItem(id.toInt()))))
        if (kind == FestivalKind.SUNRISE) {
            call("/api/sunrise/spots").andExpect(status().isOk).andExpect(jsonPath("$.data.spots[*].id", not(hasItem(id.toInt()))))
        }
    }

    private fun call(url: String): ResultActions = mvc.perform(get(url).accept(MediaType.APPLICATION_JSON))

    private fun saveEvent(name: String, startsOn: LocalDate, endsOn: LocalDate?): Long = requireNotNull(
        festivalRepository.saveAndFlush(
            Festival(name = name, venue = "광장", startDate = startsOn.toString(), startsOn = startsOn, endsOn = endsOn),
        ).id,
    )

    private fun flushAndClear() {
        entityManager.flush()
        entityManager.clear()
    }

    private fun rule(date: LocalDate, content: String) =
        SaveLandmarkDateRuleCommand(date, date, LandmarkDateRuleType.CROWDED, content, null)

    private fun tree() = sunrise().copy(
        kind = FestivalKind.TREE,
        name = "트리 카페 PLM",
        placeType = LandmarkPlaceType.STORE,
        storeType = LandmarkStoreType.CAFE,
        startsOn = TODAY.minusDays(20),
        endsOn = TODAY.plusDays(20),
        endDateStatus = LandmarkEndDateStatus.CONFIRMED,
        lightingStatus = LandmarkLightingStatus.CONFIRMED,
        lightsOnAt = LocalTime.of(17, 0),
        lightsOffAt = LocalTime.of(23, 0),
        closedWeekdays = setOf(DayOfWeek.TUESDAY),
        usageConditions = setOf(LandmarkUsageCondition.ORDER_REQUIRED),
    )

    private fun sunrise() = SaveLandmarkCommand(
        kind = FestivalKind.SUNRISE,
        name = "일출 명소 PLM",
        viewpointName = "정상 관람 구역",
        regionLabel = "제주 서귀포시",
        roadAddress = "제주 서귀포시 성산읍 일출로 284-12",
        latitude = 33.4581,
        longitude = 126.9425,
        tourApiContentId = null,
        preDawnEntry = null,
        placeType = null,
        storeType = null,
        startsOn = null,
        endsOn = null,
        endDateStatus = null,
        lightingStatus = null,
        lightsOnAt = null,
        lightsOffAt = null,
        lightingNote = null,
        operatingHours = "10:00~23:00",
        closedWeekdays = emptySet(),
        closedDaysNote = null,
        freeAdmission = false,
        admissionFee = "성인 5,000원",
        usageConditions = emptySet(),
        intro = "바다가 함께 열려요.",
        tips = listOf(SaveLandmarkTextItemCommand("오를 시간부터 계산해요", "계단 30~40분")),
        checks = listOf(SaveLandmarkTextItemCommand("주문 후 관람해요", "한 잔 이상 주문해요")),
        photoKeys = listOf("landmarks/a.webp"),
        photoCredit = "ⓒ 테스트",
        parkingName = "공용주차장",
        parkingAddress = null,
        parkingFee = LandmarkParkingFee.FREE,
        parkingNote = null,
        transit = null,
        dateRules = emptyList(),
        eventFestivalIds = emptyList(),
        sources = listOf(SaveLandmarkSourceCommand("공식 안내", "https://example.com/landmark", LandmarkSourceType.OFFICIAL, TODAY)),
    )

    companion object {
        private const val ADMIN_ID = 1L
        private const val MAP = "/api/seasonal/blooms?minLat=33.4&maxLat=33.5&minLng=126.9&maxLng=127.0"
        private val TODAY: LocalDate = LocalDate.now(ZoneId.of("Asia/Seoul"))
    }
}
