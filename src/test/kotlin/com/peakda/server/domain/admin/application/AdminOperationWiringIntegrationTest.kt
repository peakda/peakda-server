package com.peakda.server.domain.admin.application

import com.peakda.server.common.storage.ObjectStorage
import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.admin.entity.AdminAuditAction
import com.peakda.server.domain.admin.entity.AdminAuditLog
import com.peakda.server.domain.admin.entity.AdminAuditTargetType
import com.peakda.server.domain.admin.exception.SchedulerJobAlreadyRunningException
import com.peakda.server.domain.admin.exception.SchedulerJobNotFoundException
import com.peakda.server.domain.admin.repository.AdminAuditLogRepository
import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.entity.UserRole
import com.peakda.server.domain.user.repository.UserRepository
import com.peakda.server.infrastructure.scheduler.ManualJobExecutor
import com.peakda.server.infrastructure.scheduler.ManualJobRegistry
import com.peakda.server.infrastructure.scheduler.SchedulerManualJobLauncher
import com.peakda.server.infrastructure.scheduler.history.SchedulerJobRun
import com.peakda.server.infrastructure.scheduler.history.SchedulerJobRunRepository
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.verifyNoMoreInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.ApplicationContext
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.time.Instant
import java.util.UUID

/**
 * 관리자 감사 기록과 수동 잡 실행이 실제 Spring 빈 연결에서 기존 의미를 지키는지 확인한다.
 *
 * - 감사 기록은 호출한 서비스의 트랜잭션에 참여해 함께 커밋·롤백된다.
 * - 수동 실행은 등록 여부 → 실행 중 여부 → 감사 기록 → 비동기 실행 순서로 진행한다.
 * - 두 포트는 각각 하나의 구현(JPA 감사 저장, 스케줄러 수동 실행)에 연결된다. 소스 의존 검사가 보지 못하는 빈 연결을 여기서 확인한다.
 *
 * 데이터를 커밋하므로 테스트 트랜잭션을 쓰지 않고, 만든 행을 직접 지운다.
 * 비동기 실행 경계(ManualJobExecutor)만 목으로 바꿔 실제 잡은 돌지 않는다.
 */
class AdminOperationWiringIntegrationTest : IntegrationTestSupport() {

    @Autowired lateinit var auditRecorder: AdminAuditRecorder
    @Autowired lateinit var audits: AdminAuditLogRepository
    @Autowired lateinit var users: UserRepository
    @Autowired lateinit var runs: SchedulerJobRunRepository
    @Autowired lateinit var schedulerJobAdminService: SchedulerJobAdminService
    @Autowired lateinit var registry: ManualJobRegistry
    @Autowired lateinit var transactionManager: PlatformTransactionManager
    @Autowired lateinit var context: ApplicationContext

    @MockitoBean lateinit var executor: ManualJobExecutor
    @MockitoBean lateinit var storage: ObjectStorage

    private lateinit var admin: User
    private lateinit var jobName: String

    @BeforeEach
    fun setUp() {
        val suffix = UUID.randomUUID().toString().take(8)
        admin = users.saveAndFlush(User(OAuth2LoginType.KAKAO, UUID.randomUUID().toString(), "잡$suffix", role = UserRole.ADMIN))
        jobName = registry.names().first()
    }

    @AfterEach
    fun cleanUp() {
        if (!::admin.isInitialized) return
        audits.deleteAll(adminAudits())
        runs.deleteAll(runs.findAll().filter { it.jobName == jobName && it.startedAt == RUNNING_STARTED_AT })
        users.delete(admin)
    }

    @Test
    fun `감사 기록은 호출한 트랜잭션이 롤백되면 함께 사라진다`() {
        val template = TransactionTemplate(transactionManager)

        assertThatThrownBy {
            template.executeWithoutResult {
                auditRecorder.record(command("rollback"))
                assertThat(adminAudits()).hasSize(1)
                throw IllegalStateException("업무 처리 실패")
            }
        }.isInstanceOf(IllegalStateException::class.java)
        assertThat(adminAudits()).isEmpty()

        template.executeWithoutResult { auditRecorder.record(command("commit")) }
        assertThat(adminAudits().map { it.memo }).containsExactly("commit")
    }

    @Test
    fun `등록되지 않은 잡은 감사 기록과 실행 없이 찾을 수 없음 예외를 던진다`() {
        assertThatThrownBy { schedulerJobAdminService.trigger(admin.id!!, "notRegistered-${UUID.randomUUID()}") }
            .isInstanceOf(SchedulerJobNotFoundException::class.java)

        assertThat(adminAudits()).isEmpty()
        verifyNoInteractions(executor)
    }

    @Test
    fun `실행 중인 이력이 있으면 감사 기록과 실행 없이 중복 실행 예외를 던진다`() {
        runs.saveAndFlush(SchedulerJobRun(jobName = jobName, startedAt = RUNNING_STARTED_AT))

        assertThatThrownBy { schedulerJobAdminService.trigger(admin.id!!, jobName) }
            .isInstanceOf(SchedulerJobAlreadyRunningException::class.java)

        assertThat(adminAudits()).isEmpty()
        verifyNoInteractions(executor)
    }

    @Test
    fun `수동 실행은 감사 기록을 남긴 뒤 등록된 잡을 비동기 실행 경계에 넘긴다`() {
        var auditsAtLaunch = -1
        doAnswer { auditsAtLaunch = adminAudits().size; null }
            .`when`(executor).execute(registry.find(jobName)!!)

        schedulerJobAdminService.trigger(admin.id!!, jobName)

        assertThat(auditsAtLaunch).isEqualTo(1)

        val audit = adminAudits().single()
        assertThat(audit.action).isEqualTo(AdminAuditAction.SCHEDULER_JOB_TRIGGER)
        assertThat(audit.targetType).isEqualTo(AdminAuditTargetType.SCHEDULER_JOB)
        assertThat(audit.targetId).isEqualTo(0L)
        assertThat(audit.memo).isEqualTo(jobName)

        verify(executor, times(1)).execute(registry.find(jobName)!!)
        verifyNoMoreInteractions(executor)
    }

    @Test
    fun `감사와 수동 실행 포트는 각각 하나의 구현에 연결된다`() {
        assertThat(context.getBeansOfType(AdminAuditRecorder::class.java).values.single())
            .isInstanceOf(JpaAdminAuditRecorder::class.java)
        val launcher = context.getBeansOfType(ManualJobLauncher::class.java).values.single()
        assertThat(launcher).isInstanceOf(SchedulerManualJobLauncher::class.java)
        assertThat(launcher.jobNames()).isNotEmpty.isEqualTo(registry.names())
    }

    @Test
    fun `잡 목록은 등록된 수동 실행 잡을 모두 포함한다`() {
        assertThat(schedulerJobAdminService.jobs().map { it.jobName }).containsAll(registry.names())
    }

    private fun adminAudits(): List<AdminAuditLog> = audits.findAll().filter { it.adminId == admin.id }

    private fun command(memo: String) = RecordAdminAuditCommand(
        adminId = admin.id!!,
        action = AdminAuditAction.SCHEDULER_JOB_TRIGGER,
        targetType = AdminAuditTargetType.SCHEDULER_JOB,
        targetId = 0,
        memo = memo,
    )

    companion object {
        private val RUNNING_STARTED_AT: Instant = Instant.parse("2020-01-02T03:04:05Z")
    }
}
