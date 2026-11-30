package com.peakda.server.domain.festival.application

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalEditorial
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.repository.FestivalEditorialRepository
import com.peakda.server.domain.festival.repository.FestivalRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate

/**
 * 관리자 축제 목록이 이름 검색어와 종류의 모든 조합에서 조건별 AND 결과와 같은
 * 내용·ID 내림차순·전체 건수를 돌려주고, 에디토리얼을 페이지 결과에 맞춰 붙이는지 실제 PostgreSQL 로 확인한다.
 * 검색어는 앞뒤 공백을 무시하고 대소문자를 구분하지 않는 부분일치이며, `%`·`_`·`\` 는 글자 그대로 찾는다.
 * 공유 DB 에 다른 행이 있어도 깨지지 않도록 기대값은 전체 행에서 계산한다.
 */
class FestivalAdminListQueryTest : IntegrationTestSupport() {

    @Autowired
    lateinit var festivalEditorialAdminService: FestivalEditorialAdminService

    @Autowired
    lateinit var festivalRepository: FestivalRepository

    @Autowired
    lateinit var festivalEditorialRepository: FestivalEditorialRepository

    @Test
    @Transactional
    fun `검색어와 종류의 모든 조합이 조건별 AND 결과와 에디토리얼 조합을 유지한다`() {
        val alpha = saveFestival("Q4%_\\Alpha 축제", FestivalKind.FESTIVAL)
        saveFestival("q4%_\\beta 트리", FestivalKind.TREE)
        val gamma = saveFestival("Q4%_\\Gamma 일출", FestivalKind.SUNRISE)
        saveFestival("Q4X_\\Decoy 축제", FestivalKind.FESTIVAL)
        saveFestival("Q4%X\\Decoy 트리", FestivalKind.TREE)
        saveFestival("Q4%_XDecoy 축제", FestivalKind.FESTIVAL)
        festivalEditorialRepository.saveAndFlush(
            FestivalEditorial(requireNotNull(alpha.id), status = FestivalEditorialStatus.PUBLISHED, pinnedAt = PINNED_AT),
        )
        festivalEditorialRepository.saveAndFlush(
            FestivalEditorial(requireNotNull(gamma.id), status = FestivalEditorialStatus.DRAFT),
        )
        val all = festivalRepository.findAll()
        val editorials = festivalEditorialRepository.findAll().associateBy { it.festivalId }

        for (query in listOf(null, "   ", "  q4%_\\  ", "Q4%_\\ALPHA", "%", "no-match-q4")) {
            for (kind in listOf(null) + FestivalKind.entries) {
                val keyword = query?.trim().orEmpty()
                val expected = all
                    .filter { keyword.isEmpty() || it.name.uppercase().contains(keyword.uppercase()) }
                    .filter { kind == null || it.kind == kind }
                    .sortedByDescending { it.id }
                val combination = "q=$query, kind=$kind"

                val unpaged = list(query, kind, Pageable.unpaged())
                val firstPage = list(query, kind, PageRequest.of(0, 2))

                assertThat(unpaged.content.map { it.id }).describedAs(combination).isEqualTo(expected.map { it.id })
                assertThat(unpaged.totalElements).describedAs(combination).isEqualTo(expected.size.toLong())
                assertThat(unpaged.content.map { Triple(it.hasEditorial, it.editorialStatus, it.pinnedAt) })
                    .describedAs(combination)
                    .isEqualTo(
                        expected.map {
                            val editorial = editorials[it.id]
                            Triple(editorial != null, editorial?.status, editorial?.pinnedAt)
                        },
                    )
                assertThat(firstPage.content.map { it.id }).describedAs(combination)
                    .isEqualTo(expected.take(2).map { it.id })
                assertThat(firstPage.totalElements).describedAs(combination).isEqualTo(expected.size.toLong())
            }
        }
    }

    @Test
    @Transactional
    fun `다음 페이지와 범위 밖 페이지도 같은 조건과 전체 건수를 유지한다`() {
        repeat(3) { saveFestival("Q4P\\$it 트리", FestivalKind.TREE) }
        val expected = festivalRepository.findAll()
            .filter { it.kind == FestivalKind.TREE && it.name.uppercase().contains("Q4P\\") }
            .mapNotNull { it.id }
            .sortedDescending()

        val second = list(" q4p\\ ", FestivalKind.TREE, PageRequest.of(1, 2))
        val beyond = list(" q4p\\ ", FestivalKind.TREE, PageRequest.of(expected.size, 1))

        assertThat(second.content.map { it.id }).isEqualTo(expected.drop(2).take(2))
        assertThat(beyond.content).isEmpty()
        assertThat(listOf(second, beyond).map { it.totalElements }).containsOnly(expected.size.toLong())
    }

    private fun list(query: String?, kind: FestivalKind?, pageable: Pageable) =
        festivalEditorialAdminService.list(query, kind, TODAY, pageable)

    private fun saveFestival(name: String, kind: FestivalKind): Festival =
        festivalRepository.saveAndFlush(Festival(name, "q4 fixture", "2026-01-01", kind = kind))

    private companion object {
        val TODAY: LocalDate = LocalDate.parse("2026-11-30")
        val PINNED_AT: Instant = Instant.parse("2026-11-01T00:00:00Z")
    }
}
