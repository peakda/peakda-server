package com.peakda.server.domain.attraction.repository

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.attraction.application.AttractionEligibilityProperties
import com.peakda.server.domain.attraction.entity.Attraction
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Transactional

/** 서비스 대상 명소 쿼리가 제외 분류(관광공사 분류체계 소분류)를 실제 PostgreSQL 에서 빼는지 확인한다. */
@Transactional
class AttractionEligibilityQueryTest : IntegrationTestSupport() {

    @Autowired lateinit var attractions: AttractionRepository

    @Test
    fun `제외 분류 명소는 빼고 분류가 없는 명소는 남긴다`() {
        val fixture = fixture()

        val ids = attractions.findVisibleIdsByIdInAndContentTypes(fixture.all, setOf("12"), setOf(EXCLUDED))
        val inBox = attractions.findVisibleInBoundingBoxByContentTypes(setOf("12"), setOf(EXCLUDED), LAT - 0.01, LAT + 0.01, LNG - 0.01, LNG + 0.01)
            .mapNotNull { it.id }

        assertThat(ids).containsExactlyInAnyOrder(fixture.landmark, fixture.uncategorized)
        assertThat(inBox.filter { it in fixture.all }).containsExactlyInAnyOrder(fixture.landmark, fixture.uncategorized)
    }

    @Test
    fun `제외 분류가 비어 있으면 기존처럼 공개·대상 유형만 본다`() {
        val fixture = fixture()

        val ids = attractions.findVisibleIdsByIdInAndContentTypes(fixture.all, setOf("12"), emptySet())
        val inBox = attractions.findVisibleInBoundingBoxByContentTypes(setOf("12"), emptySet(), LAT - 0.01, LAT + 0.01, LNG - 0.01, LNG + 0.01)
            .mapNotNull { it.id }

        assertThat(ids).containsExactlyInAnyOrder(fixture.landmark, fixture.uncategorized, fixture.business)
        assertThat(inBox.filter { it in fixture.all }).containsExactlyInAnyOrder(fixture.landmark, fixture.uncategorized, fixture.business)
    }

    @Test
    fun `설정의 대상 판정도 같은 기준이다`() {
        val properties = AttractionEligibilityProperties(setOf("12"), setOf(EXCLUDED))

        assertThat(properties.isEligible("12", "HS011100")).isTrue()
        assertThat(properties.isEligible("12", null)).isTrue()
        assertThat(properties.isEligible("12", EXCLUDED)).isFalse()
        assertThat(properties.isEligible("39", "HS011100")).isFalse()
        assertThat(properties.isEligible(null, null)).isFalse()
    }

    private fun fixture(): Fixture {
        val landmark = save("E1 근대건축 은행지점", "12", "HS011100", visible = true)
        val uncategorized = save("E1 분류 없음", "12", null, visible = true)
        val business = save("E1 한방 체험 업체", "12", EXCLUDED, visible = true)
        val restaurant = save("E1 음식점", "39", "FD010100", visible = true)
        val hidden = save("E1 비공개", "12", "HS011100", visible = false)
        return Fixture(landmark, uncategorized, business, listOf(landmark, uncategorized, business, restaurant, hidden))
    }

    private fun save(title: String, contentType: String, category: String?, visible: Boolean): Long =
        attractions.saveAndFlush(
            Attraction(
                tourApiContentId = "e1-$title",
                contentTypeCode = contentType,
                title = title,
                latitude = LAT,
                longitude = LNG,
            ).also {
                it.lclsSystmMinor = category
                it.visible = visible
            },
        ).id!!

    private data class Fixture(val landmark: Long, val uncategorized: Long, val business: Long, val all: List<Long>)

    private companion object {
        const val EXCLUDED = "EX050300"
        const val LAT = 12.345
        const val LNG = 98.765
    }
}
