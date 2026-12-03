package com.peakda.server.domain.spot.application

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.admin.application.AdminAuditRecorder
import com.peakda.server.domain.admin.entity.AdminAuditAction
import com.peakda.server.domain.admin.entity.AdminAuditTargetType
import com.peakda.server.domain.admin.repository.AdminAuditLogRepository
import com.peakda.server.domain.attraction.application.AttractionEligibilityProperties
import com.peakda.server.domain.attraction.entity.Attraction
import com.peakda.server.domain.attraction.repository.AttractionRepository
import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.search.application.SearchService
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.exception.SpotNotFoundException
import com.peakda.server.domain.spot.repository.SpotRepository
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.repository.UserRepository
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.Sort
import org.springframework.transaction.annotation.Transactional
import org.springframework.data.domain.PageRequest as SpringPageRequest

/** 관리자 명소 숨김·해제와 목록 검색을 실제 PostgreSQL 로 확인한다. */
@Transactional
class SpotAdminServiceTest : IntegrationTestSupport() {

    @Autowired lateinit var spots: SpotRepository
    @Autowired lateinit var attractions: AttractionRepository
    @Autowired lateinit var users: UserRepository
    @Autowired lateinit var auditLogs: AdminAuditLogRepository
    @Autowired lateinit var auditRecorder: AdminAuditRecorder
    @Autowired lateinit var searchService: SearchService

    private lateinit var service: SpotAdminService
    private var adminId = 0L

    @BeforeEach
    fun setUp() {
        service = SpotAdminService(spots, attractions, AttractionEligibilityProperties(setOf("12"), setOf(EXCLUDED)), auditRecorder)
        adminId = users.saveAndFlush(User(OAuth2LoginType.KAKAO, "sa-admin", "SA관리자")).id!!
    }

    @Test
    fun `숨긴 사용자 장소는 검색에서 빠지고 해제하면 다시 나온다`() {
        val spot = saveLocal("SA벌툰 안산중앙역지점")

        val hidden = service.updateVisibility(adminId, spot, hidden = true, memo = "  만화카페  ")
        assertThat(hidden.visible).isFalse()
        assertThat(hidden.hiddenByAdmin).isTrue()
        assertThat(searchIds("SA벌툰")).doesNotContain(spot)

        val restored = service.updateVisibility(adminId, spot, hidden = false, memo = null)
        assertThat(restored.visible).isTrue()
        assertThat(restored.hiddenByAdmin).isFalse()
        assertThat(searchIds("SA벌툰")).contains(spot)

        val logs = auditLogs.findAll().filter { it.targetType == AdminAuditTargetType.SPOT && it.targetId == spot }
        assertThat(logs.map { it.action }).containsExactly(AdminAuditAction.SPOT_HIDE, AdminAuditAction.SPOT_UNHIDE)
        assertThat(logs.map { it.memo }).containsExactly("만화카페", null)
        assertThat(logs.map { it.adminId }).containsOnly(adminId)
    }

    @Test
    fun `관광지 숨김을 해제하면 명소 기준에 맞을 때만 다시 노출한다`() {
        val landmark = saveAttractionSpot("SA구 조선은행 지점", "HS011100")
        val business = saveAttractionSpot("SA한방 체험 업체", EXCLUDED)

        listOf(landmark, business).forEach { service.updateVisibility(adminId, it, hidden = true, memo = null) }
        val landmarkRestored = service.updateVisibility(adminId, landmark, hidden = false, memo = null)
        val businessRestored = service.updateVisibility(adminId, business, hidden = false, memo = null)

        assertThat(landmarkRestored.visible).isTrue()
        assertThat(businessRestored.visible).isFalse()
        assertThat(businessRestored.hiddenByAdmin).isFalse()
        assertThat(businessRestored.categoryExcluded).isTrue()
        assertThat(businessRestored.categoryCodes).containsExactly("EX", "EX05", EXCLUDED)
    }

    @Test
    fun `목록은 공개 여부와 관계없이 이름·종류·숨김으로 찾고 LIKE 특수문자를 글자로 본다`() {
        val local = saveLocal("SA목록 100% 매장")
        val other = saveLocal("SA목록 1000 매장")
        val attraction = saveAttractionSpot("SA목록 관광지", "HS011100")
        service.updateVisibility(adminId, local, hidden = true, memo = null)

        assertThat(ids(service.list("SA목록 100%", null, null))).containsExactly(local)
        assertThat(ids(service.list("SA목록", SpotType.LOCAL, null))).containsExactly(other, local)
        assertThat(ids(service.list("SA목록", null, true))).containsExactly(local)
        assertThat(ids(service.list("SA목록", SpotType.ATTRACTION, false))).containsExactly(attraction)
        assertThat(ids(service.list("  SA목록  ", null, null))).containsExactly(attraction, other, local)
    }

    @Test
    fun `없는 스팟은 찾을 수 없다`() {
        assertThatThrownBy { service.updateVisibility(adminId, Long.MAX_VALUE, hidden = true, memo = null) }
            .isInstanceOf(SpotNotFoundException::class.java)
    }

    private fun searchIds(query: String): List<Long> =
        searchService.searchSpots(null, query, PageRequest(page = 0, size = 50)).content.map { it.spotId }

    private fun ids(page: org.springframework.data.domain.Page<SpotAdminView>): List<Long> = page.content.map { it.id }

    private fun SpotAdminService.list(q: String, type: SpotType?, hidden: Boolean?) =
        list(q, type, hidden, SpringPageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "id")))

    private fun saveLocal(name: String): Long =
        spots.saveAndFlush(Spot(SpotType.LOCAL, name = name, latitude = 37.5, longitude = 127.0)).id!!

    private fun saveAttractionSpot(name: String, category: String): Long {
        val attraction = attractions.saveAndFlush(
            Attraction(tourApiContentId = "sa-$name", contentTypeCode = "12", title = name, latitude = 37.5, longitude = 127.0).also {
                it.lclsSystmMajor = category.take(2)
                it.lclsSystmMedium = category.take(4)
                it.lclsSystmMinor = category
            },
        )
        return spots.saveAndFlush(
            Spot(SpotType.ATTRACTION, attractionId = attraction.id, name = name, latitude = 37.5, longitude = 127.0),
        ).id!!
    }

    private companion object {
        const val EXCLUDED = "EX050300"
    }
}
