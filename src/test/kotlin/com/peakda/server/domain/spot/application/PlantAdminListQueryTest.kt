package com.peakda.server.domain.spot.application

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.spot.entity.Plant
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.repository.PlantRepository
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.repository.UserRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.transaction.annotation.Transactional

/**
 * 관리자 식물 목록이 상태와 제안 여부의 모든 조합에서 조건별 AND 결과와 같은
 * 내용·ID 내림차순·전체 건수를 돌려주고, 제안자 닉네임을 페이지 결과에 맞춰 붙이는지 실제 PostgreSQL 로 확인한다.
 * 공유 DB 에 다른 행이 있어도 깨지지 않도록 기대값은 전체 행에서 계산한다.
 */
class PlantAdminListQueryTest : IntegrationTestSupport() {

    @Autowired
    lateinit var plantAdminService: PlantAdminService

    @Autowired
    lateinit var plantRepository: PlantRepository

    @Autowired
    lateinit var userRepository: UserRepository

    @Test
    @Transactional
    fun `상태와 제안 여부의 모든 조합이 조건별 AND 결과와 제안자 닉네임을 유지한다`() {
        val suggester = saveUser("Q3제안자")
        val other = saveUser("Q3다른이")
        savePlant("Q3 active suggested", PlantStatus.ACTIVE, suggester.id)
        savePlant("Q3 active curated", PlantStatus.ACTIVE, null)
        savePlant("Q3 pending suggested", PlantStatus.PENDING, suggester.id)
        savePlant("Q3 pending other", PlantStatus.PENDING, other.id)
        savePlant("Q3 pending curated", PlantStatus.PENDING, null)
        savePlant("Q3 rejected orphan", PlantStatus.REJECTED, MISSING_USER_ID)
        savePlant("Q3 rejected curated", PlantStatus.REJECTED, null)
        val all = plantRepository.findAll()
        val nicknames = userRepository.findAllById(all.mapNotNull { it.suggestedByUserId }.distinct())
            .associate { requireNotNull(it.id) to it.nickname }

        for (status in listOf(null) + PlantStatus.entries) {
            for (suggestedOnly in listOf(true, false)) {
                val expected = all
                    .filter { status == null || it.status == status }
                    .filter { !suggestedOnly || it.suggestedByUserId != null }
                    .sortedByDescending { it.id }
                val combination = "status=$status, suggestedOnly=$suggestedOnly"

                val unpaged = plantAdminService.list(status, suggestedOnly, Pageable.unpaged())
                val firstPage = plantAdminService.list(status, suggestedOnly, PageRequest.of(0, 2))

                assertThat(unpaged.content.map { it.id }).describedAs(combination).isEqualTo(expected.map { it.id })
                assertThat(unpaged.totalElements).describedAs(combination).isEqualTo(expected.size.toLong())
                assertThat(unpaged.content.map { it.suggestedByUserId to it.suggestedByNickname })
                    .describedAs(combination)
                    .isEqualTo(expected.map { it.suggestedByUserId to it.suggestedByUserId?.let(nicknames::get) })
                assertThat(firstPage.content.map { it.id }).describedAs(combination)
                    .isEqualTo(expected.take(2).map { it.id })
                assertThat(firstPage.totalElements).describedAs(combination).isEqualTo(expected.size.toLong())
            }
        }
    }

    @Test
    @Transactional
    fun `다음 페이지와 범위 밖 페이지도 같은 조건과 전체 건수를 유지한다`() {
        val suggester = saveUser("Q3페이지")
        repeat(3) { savePlant("Q3 page $it", PlantStatus.PENDING, suggester.id) }
        val expected = plantRepository.findAll()
            .filter { it.status == PlantStatus.PENDING && it.suggestedByUserId != null }
            .sortedByDescending { it.id }
        val secondExpected = expected.drop(2).take(2)
        val nicknames = userRepository.findAllById(secondExpected.mapNotNull { it.suggestedByUserId })
            .associate { requireNotNull(it.id) to it.nickname }

        val second = plantAdminService.list(PlantStatus.PENDING, true, PageRequest.of(1, 2))
        val beyond = plantAdminService.list(PlantStatus.PENDING, true, PageRequest.of(expected.size, 1))

        assertThat(second.content.map { it.id }).isEqualTo(secondExpected.map { it.id })
        assertThat(second.content.map { it.suggestedByNickname })
            .isEqualTo(secondExpected.map { it.suggestedByUserId?.let(nicknames::get) })
        assertThat(beyond.content).isEmpty()
        assertThat(listOf(second, beyond).map { it.totalElements }).containsOnly(expected.size.toLong())
    }

    private fun savePlant(name: String, status: PlantStatus, suggestedByUserId: Long?): Plant =
        plantRepository.saveAndFlush(Plant(name, 0, status, suggestedByUserId))

    private fun saveUser(nickname: String): User =
        userRepository.saveAndFlush(User(OAuth2LoginType.KAKAO, "q3-$nickname", nickname))

    private companion object {
        /** users 에 없는 제안자. plants.suggested_by_user_id 는 FK 가 없어 탈퇴·삭제된 제안자가 남을 수 있다. */
        const val MISSING_USER_ID = 930_001L
    }
}
