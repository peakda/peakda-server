package com.peakda.server.domain.user.repository

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.user.entity.SignupChannel
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.entity.UserRole
import com.peakda.server.domain.user.entity.UserStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.transaction.annotation.Transactional

/**
 * 백오피스 사용자 검색이 닉네임 리터럴 검색과 세 선택 필터의 모든 조합에서
 * 조건별 AND 결과와 같은 내용·순서·전체 건수를 돌려주는지 실제 PostgreSQL 로 확인한다.
 * 공유 DB 에 다른 행이 있어도 깨지지 않도록 기대값은 전체 행에서 계산한다.
 */
class UserAdminSearchTest : IntegrationTestSupport() {

    @Autowired
    lateinit var userRepository: UserRepository

    @Test
    @Transactional
    fun `닉네임 검색어와 상태 역할 가입채널의 모든 조합이 조건별 AND 결과와 같다`() {
        saveUser("Q2%_\\Alpha", UserStatus.ACTIVE, UserRole.ADMIN, SignupChannel.APP)
        saveUser("q2%_\\beta", UserStatus.SUSPENDED, UserRole.USER, SignupChannel.APP)
        saveUser("Q2%_\\Gamma", UserStatus.ACTIVE, UserRole.USER, SignupChannel.WEB)
        saveUser("Q2X_\\Decoy", UserStatus.ACTIVE, UserRole.ADMIN, SignupChannel.APP)
        saveUser("Q2%X\\Decoy", UserStatus.SUSPENDED, UserRole.ADMIN, SignupChannel.WEB)
        saveUser("Q2%_XDecoy", UserStatus.ACTIVE, UserRole.USER, SignupChannel.APP)
        val all = userRepository.findAll()

        for (keyword in listOf(null, "q2%_\\", "Q2", "%", "no-match-q2")) {
            for (status in listOf(null, UserStatus.ACTIVE)) {
                for (role in listOf(null, UserRole.ADMIN)) {
                    for (channel in listOf(null, SignupChannel.APP)) {
                        val expected = all
                            .filter { keyword == null || it.nickname.lowercase().contains(keyword.lowercase()) }
                            .filter { status == null || it.status == status }
                            .filter { role == null || it.role == role }
                            .filter { channel == null || it.signupChannel == channel }
                            .mapNotNull { it.id }
                            .sortedDescending()
                        val combination = "q=$keyword, status=$status, role=$role, channel=$channel"

                        val unpaged = search(keyword, status, role, channel, Pageable.unpaged())
                        val firstPage = search(keyword, status, role, channel, PageRequest.of(0, 2))

                        assertThat(unpaged.content.map { it.id }).describedAs(combination).isEqualTo(expected)
                        assertThat(firstPage.content.map { it.id }).describedAs(combination).isEqualTo(expected.take(2))
                        assertThat(firstPage.totalElements).describedAs(combination).isEqualTo(expected.size.toLong())
                    }
                }
            }
        }
    }

    @Test
    @Transactional
    fun `다음 페이지와 범위 밖 페이지도 같은 조건과 전체 건수를 유지한다`() {
        saveUser("Q2P\\1", UserStatus.ACTIVE, UserRole.USER, SignupChannel.APP)
        saveUser("Q2P\\2", UserStatus.ACTIVE, UserRole.USER, SignupChannel.APP)
        saveUser("Q2P\\3", UserStatus.ACTIVE, UserRole.USER, SignupChannel.APP)
        val expected = userRepository.findAll()
            .filter { it.nickname.lowercase().contains("q2p\\") && it.status == UserStatus.ACTIVE }
            .mapNotNull { it.id }
            .sortedDescending()

        val second = search("q2p\\", UserStatus.ACTIVE, null, null, PageRequest.of(1, 2))
        val beyond = search("q2p\\", UserStatus.ACTIVE, null, null, PageRequest.of(expected.size, 1))

        assertThat(second.content.map { it.id }).isEqualTo(expected.drop(2).take(2))
        assertThat(beyond.content).isEmpty()
        assertThat(listOf(second, beyond).map { it.totalElements }).containsOnly(expected.size.toLong())
    }

    private fun search(
        keyword: String?,
        status: UserStatus?,
        role: UserRole?,
        channel: SignupChannel?,
        pageable: Pageable,
    ) = userRepository.findAdminUsers(patternOf(keyword), status, role, channel, pageable)

    /** UserAdminService 와 같은 방식으로 LIKE 와일드카드를 이스케이프한다. */
    private fun patternOf(keyword: String?): String? {
        if (keyword == null) return null
        val escaped = keyword.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
        return "%$escaped%"
    }

    private fun saveUser(nickname: String, status: UserStatus, role: UserRole, channel: SignupChannel): User =
        userRepository.saveAndFlush(
            User(
                OAuth2LoginType.KAKAO,
                "q2-$nickname",
                nickname,
                status = status,
                role = role,
                signupChannel = channel,
            ),
        )
}
