package com.peakda.server.domain.admin.repository

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.admin.entity.AdminAuditAction
import com.peakda.server.domain.admin.entity.AdminAuditLog
import com.peakda.server.domain.admin.entity.AdminAuditTargetType
import com.peakda.server.domain.user.entity.SignupChannel
import com.peakda.server.domain.user.entity.UserRole
import com.peakda.server.domain.user.entity.UserStatus
import com.peakda.server.domain.user.repository.UserRepository
import com.peakda.server.infrastructure.scheduler.history.SchedulerJobRunRepository
import com.peakda.server.infrastructure.scheduler.history.SchedulerJobStatus
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.InvalidDataAccessApiUsageException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * 백오피스 목록 API 의 선택 필터가 PostgreSQL 에서 실제로 실행되는지 검증한다.
 *
 * 이 쿼리들을 `(:param IS NULL OR ...)` 로 작성하면 Hibernate 가 같은 이름의 파라미터를
 * 두 개의 placeholder 로 펴는데, `IS NULL` 쪽은 타입을 유추할 문맥이 없어 PostgreSQL 이
 * `could not determine data type of parameter $N` (SQLState 42P18) 으로 거부한다.
 * 문자열을 `LOWER()` 에 null 로 넣는 경우도 `function lower(bytea) does not exist` 로 실패한다.
 *
 * 두 실패 모두 컴파일과 mock 기반 단위 테스트로는 잡히지 않고 런타임 500 으로만 드러나므로,
 * 실제 컨테이너에 붙여 **모든 필터가 비어 있는** 최악의 조합을 실행해 둔다.
 */
class AdminOptionalFilterQueryTest : IntegrationTestSupport() {

    @Autowired
    lateinit var adminAuditLogRepository: AdminAuditLogRepository

    @Autowired
    lateinit var schedulerJobRunRepository: SchedulerJobRunRepository

    @Autowired
    lateinit var userRepository: UserRepository

    @Test
    fun `감사 로그 조회는 세 필터가 모두 비어도 실행된다`() {
        assertThatCode {
            adminAuditLogRepository.search(
                targetType = null,
                targetId = null,
                adminId = null,
                pageable = PAGEABLE,
            )
        }.doesNotThrowAnyException()
    }

    @Test
    @Transactional
    fun `감사 로그의 페이지와 전체 건수에 같은 필터가 적용되고 ID 내림차순을 유지한다`() {
        val adminId = 810_001L
        val targetId = 810_002L
        val matching = AdminAuditTargetType.USER
        adminAuditLogRepository.saveAllAndFlush(
            listOf(
                AdminAuditLog(adminId, AdminAuditAction.USER_SUSPEND, matching, targetId),
                AdminAuditLog(adminId, AdminAuditAction.USER_UNSUSPEND, matching, targetId),
                AdminAuditLog(adminId, AdminAuditAction.USER_SUSPEND, matching, targetId + 1),
                AdminAuditLog(adminId + 1, AdminAuditAction.USER_SUSPEND, matching, targetId),
                AdminAuditLog(adminId, AdminAuditAction.PLANT_UPDATE, AdminAuditTargetType.PLANT, targetId),
            ),
        )
        // 공유 DB 에 같은 조건의 행이 남아 있어도 깨지지 않도록 기대값을 전체 행에서 계산한다.
        val expected = adminAuditLogRepository.findAll()
            .filter { it.targetType == matching && it.targetId == targetId && it.adminId == adminId }
            .mapNotNull { it.id }
            .sortedDescending()
        assertThat(expected).hasSizeGreaterThanOrEqualTo(2)
        val lastIndex = expected.lastIndex

        val first = adminAuditLogRepository.search(matching, targetId, adminId, PageRequest.of(0, 1))
        val last = adminAuditLogRepository.search(matching, targetId, adminId, PageRequest.of(lastIndex, 1))
        val beyond = adminAuditLogRepository.search(matching, targetId, adminId, PageRequest.of(lastIndex + 1, 1))
        val unpaged = adminAuditLogRepository.search(matching, targetId, adminId, Pageable.unpaged())

        assertThat(first.content.map { it.id }).containsExactly(expected.first())
        assertThat(first.hasNext()).isTrue()
        assertThat(last.content.map { it.id }).containsExactly(expected.last())
        assertThat(last.hasNext()).isFalse()
        assertThat(beyond.content).isEmpty()
        assertThat(unpaged.content.map { it.id }).isEqualTo(expected)
        assertThat(listOf(first, last, beyond, unpaged).map { it.totalElements })
            .containsOnly(expected.size.toLong())
    }

    @Test
    @Transactional
    fun `감사 로그의 여덟 가지 필터 조합이 각 조건의 AND 결과와 같다`() {
        val adminId = 820_001L
        val targetId = 820_002L
        val targetType = AdminAuditTargetType.USER
        adminAuditLogRepository.saveAllAndFlush(
            listOf(
                AdminAuditLog(adminId, AdminAuditAction.USER_SUSPEND, targetType, targetId),
                AdminAuditLog(adminId, AdminAuditAction.USER_UNSUSPEND, targetType, targetId + 1),
                AdminAuditLog(adminId + 1, AdminAuditAction.USER_SUSPEND, targetType, targetId),
                AdminAuditLog(adminId, AdminAuditAction.PLANT_UPDATE, AdminAuditTargetType.PLANT, targetId),
                AdminAuditLog(adminId + 1, AdminAuditAction.PLANT_UPDATE, AdminAuditTargetType.PLANT, targetId + 1),
            ),
        )
        val all = adminAuditLogRepository.findAll()

        for (typeFilter in listOf(null, targetType)) {
            for (targetFilter in listOf(null, targetId)) {
                for (adminFilter in listOf(null, adminId)) {
                    val expected = all
                        .filter { typeFilter == null || it.targetType == typeFilter }
                        .filter { targetFilter == null || it.targetId == targetFilter }
                        .filter { adminFilter == null || it.adminId == adminFilter }
                        .mapNotNull { it.id }
                        .sortedDescending()
                    val combination = "type=$typeFilter, target=$targetFilter, admin=$adminFilter"

                    val unpaged = adminAuditLogRepository.search(typeFilter, targetFilter, adminFilter, Pageable.unpaged())
                    val firstPage = adminAuditLogRepository.search(typeFilter, targetFilter, adminFilter, PageRequest.of(0, 2))

                    assertThat(unpaged.content.map { it.id }).describedAs(combination).isEqualTo(expected)
                    assertThat(firstPage.content.map { it.id }).describedAs(combination).isEqualTo(expected.take(2))
                    assertThat(firstPage.totalElements).describedAs(combination).isEqualTo(expected.size.toLong())
                }
            }
        }
    }

    @Test
    fun `감사 로그 조회는 JPA가 지원하는 범위를 벗어난 페이지 오프셋을 거부한다`() {
        assertThatThrownBy {
            adminAuditLogRepository.search(null, null, null, PageRequest.of(Int.MAX_VALUE, 2))
        }.isInstanceOf(InvalidDataAccessApiUsageException::class.java)
            .hasMessageContaining("Page offset exceeds Integer.MAX_VALUE")
    }

    @Test
    fun `잡 실행 이력 조회는 세 필터가 모두 비어도 실행된다`() {
        assertThatCode {
            schedulerJobRunRepository.findRuns(
                jobName = null,
                status = null,
                since = null,
                pageable = PAGEABLE,
            )
        }.doesNotThrowAnyException()
    }

    @Test
    fun `잡 실행 이력 조회는 세 필터를 모두 지정해도 실행된다`() {
        assertThatCode {
            schedulerJobRunRepository.findRuns(
                jobName = "bloomEstimate",
                status = SchedulerJobStatus.FAILED,
                since = Instant.now().minusSeconds(86_400),
                pageable = PAGEABLE,
            )
        }.doesNotThrowAnyException()
    }

    @Test
    fun `사용자 검색은 검색어와 필터가 모두 비어도 실행된다`() {
        assertThatCode {
            userRepository.findAdminUsers(
                nicknamePattern = null,
                status = null,
                role = null,
                signupChannel = null,
                pageable = PAGEABLE,
            )
        }.doesNotThrowAnyException()
    }

    @Test
    fun `사용자 검색은 검색어와 필터를 모두 지정해도 실행된다`() {
        assertThatCode {
            userRepository.findAdminUsers(
                nicknamePattern = "%운영%",
                status = UserStatus.ACTIVE,
                role = UserRole.ADMIN,
                signupChannel = SignupChannel.APP,
                pageable = PAGEABLE,
            )
        }.doesNotThrowAnyException()
    }

    companion object {
        private val PAGEABLE = PageRequest.of(0, 20)
    }
}
