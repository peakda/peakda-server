package com.peakda.server.domain.admin.application

import com.peakda.server.domain.admin.entity.AdminAuditAction
import com.peakda.server.domain.admin.entity.AdminAuditTargetType
import com.peakda.server.domain.admin.exception.SchedulerJobAlreadyRunningException
import com.peakda.server.domain.admin.exception.SchedulerJobNotFoundException
import com.peakda.server.domain.admin.presentation.response.SchedulerJobRunDetailResponse
import com.peakda.server.domain.admin.presentation.response.SchedulerJobRunResponse
import com.peakda.server.infrastructure.scheduler.history.SchedulerJobRun
import com.peakda.server.infrastructure.scheduler.history.SchedulerJobRunRepository
import com.peakda.server.infrastructure.scheduler.history.SchedulerJobStatus
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.test.util.ReflectionTestUtils
import java.time.Instant
import java.util.Optional
import org.junit.jupiter.api.Test
import org.mockito.Mockito.inOrder
import org.mockito.Mockito.mock
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.verifyNoMoreInteractions
import org.mockito.Mockito.`when`

class SchedulerJobAdminServiceTest {

    private val repository = mock(SchedulerJobRunRepository::class.java)
    private val launcher = mock(ManualJobLauncher::class.java).also {
        `when`(it.jobNames()).thenReturn(listOf("alpha", "beta"))
    }
    private val auditRecorder = mock(AdminAuditRecorder::class.java)
    private val service = SchedulerJobAdminService(repository, launcher, auditRecorder)

    @Test
    fun `잡 목록은 최근 실행을 한 번에 조회한다`() {
        `when`(repository.findLatestRunPerJob()).thenReturn(emptyList())

        service.jobs()

        verify(repository, times(1)).findLatestRunPerJob()
        verifyNoMoreInteractions(repository)
    }

    @Test
    fun `실행 이력은 since 를 포함한 통합 조건 쿼리로 조회한다`() {
        val pageable = PageRequest.of(0, 20)
        val since = Instant.parse("2026-07-27T00:00:00Z")
        val run = schedulerRun(id = 10L, errorMessage = "boom", errorStack = "stacktrace")
        `when`(repository.findRuns("alpha", SchedulerJobStatus.FAILED, since, pageable))
            .thenReturn(PageImpl(listOf(run), pageable, 1))

        val runs = service.runs("alpha", SchedulerJobStatus.FAILED, since, pageable)

        verify(repository, times(1)).findRuns("alpha", SchedulerJobStatus.FAILED, since, pageable)
        val response = SchedulerJobRunResponse.summaryOf(runs.content.single())
        assertThat(response.errorMessage).isEqualTo("boom")
        assertThat(response::class.java.declaredFields.map { it.name })
            .doesNotContain("errorStack")
    }

    @Test
    fun `실행 상세는 별도 응답 타입으로 오류 스택을 포함한다`() {
        val run = schedulerRun(id = 10L, errorMessage = "boom", errorStack = "stacktrace")
        `when`(repository.findById(10L)).thenReturn(Optional.of(run))

        val response = SchedulerJobRunDetailResponse.of(service.run(10L))

        assertThat(response.errorMessage).isEqualTo("boom")
        assertThat(response.errorStack).isEqualTo("stacktrace")
    }

    @Test
    fun `존재하지 않는 실행 상세는 스케줄러 잡 없음 예외를 던진다`() {
        `when`(repository.findById(404L)).thenReturn(Optional.empty())

        assertThatThrownBy { service.run(404L) }
            .isInstanceOf(SchedulerJobNotFoundException::class.java)
    }

    @Test
    fun `잡 목록은 수동 실행 잡과 이력에만 있는 잡을 합쳐 이름순으로 돌려준다`() {
        `when`(repository.findLatestRunPerJob()).thenReturn(listOf(schedulerRun(id = 1L, errorMessage = null, errorStack = null, jobName = "aaa")))

        assertThat(service.jobs().map { it.jobName }).containsExactly("aaa", "alpha", "beta")
    }

    @Test
    fun `등록되지 않은 잡 수동 실행은 실행 중 조회·감사·실행 없이 거부한다`() {
        assertThatThrownBy { service.trigger(1L, "gamma") }
            .isInstanceOf(SchedulerJobNotFoundException::class.java)

        verifyNoInteractions(repository, auditRecorder)
        verify(launcher, times(0)).launch("gamma")
    }

    @Test
    fun `실행 중인 잡 수동 실행은 감사·실행 없이 거부한다`() {
        `when`(repository.existsByJobNameAndStatus("alpha", SchedulerJobStatus.RUNNING)).thenReturn(true)

        assertThatThrownBy { service.trigger(1L, "alpha") }
            .isInstanceOf(SchedulerJobAlreadyRunningException::class.java)

        verifyNoInteractions(auditRecorder)
        verify(launcher, times(0)).launch("alpha")
    }

    @Test
    fun `수동 실행은 감사 기록 후 잡을 시작한다`() {
        `when`(repository.existsByJobNameAndStatus("alpha", SchedulerJobStatus.RUNNING)).thenReturn(false)

        service.trigger(7L, "alpha")

        val order = inOrder(auditRecorder, launcher)
        order.verify(auditRecorder).record(
            RecordAdminAuditCommand(
                adminId = 7L,
                action = AdminAuditAction.SCHEDULER_JOB_TRIGGER,
                targetType = AdminAuditTargetType.SCHEDULER_JOB,
                targetId = 0,
                memo = "alpha",
            ),
        )
        order.verify(launcher).launch("alpha")
    }

    private fun schedulerRun(
        id: Long,
        errorMessage: String?,
        errorStack: String?,
        jobName: String = "alpha",
    ): SchedulerJobRun {
        val run = SchedulerJobRun(
            jobName = jobName,
            startedAt = Instant.parse("2026-07-28T00:00:00Z"),
        )
        run.fail(Instant.parse("2026-07-28T00:01:00Z"), errorMessage, errorStack)
        ReflectionTestUtils.setField(run, "id", id)
        return run
    }
}
