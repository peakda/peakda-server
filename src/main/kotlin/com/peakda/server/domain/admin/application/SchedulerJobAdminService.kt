package com.peakda.server.domain.admin.application

import com.peakda.server.domain.admin.entity.AdminAuditAction
import com.peakda.server.domain.admin.entity.AdminAuditTargetType
import com.peakda.server.domain.admin.exception.SchedulerJobAlreadyRunningException
import com.peakda.server.domain.admin.exception.SchedulerJobNotFoundException
import com.peakda.server.infrastructure.scheduler.ManualJobExecutor
import com.peakda.server.infrastructure.scheduler.ManualJobRegistry
import com.peakda.server.infrastructure.scheduler.history.SchedulerJobRunRepository
import com.peakda.server.infrastructure.scheduler.history.SchedulerJobStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class SchedulerJobAdminService(
    private val schedulerJobRunRepository: SchedulerJobRunRepository,
    private val manualJobRegistry: ManualJobRegistry,
    private val manualJobExecutor: ManualJobExecutor,
    private val adminAuditRecorder: AdminAuditRecorder,
) {

    @Transactional(readOnly = true)
    fun jobs(): List<SchedulerJobView> {
        val latestRunsByJobName = schedulerJobRunRepository.findLatestRunPerJob()
            .associateBy { it.jobName }
        val names = (manualJobRegistry.names() + latestRunsByJobName.keys)
            .distinct()
            .sorted()
        return names.map { jobName ->
            SchedulerJobView(jobName = jobName, latestRun = latestRunsByJobName[jobName]?.let(SchedulerJobRunView::from))
        }
    }

    @Transactional(readOnly = true)
    fun runs(
        jobName: String?,
        status: SchedulerJobStatus?,
        since: Instant?,
        pageable: Pageable,
    ): Page<SchedulerJobRunView> {
        return schedulerJobRunRepository.findRuns(jobName, status, since, pageable)
            .map(SchedulerJobRunView::from)
    }

    @Transactional(readOnly = true)
    fun run(id: Long): SchedulerJobRunView {
        val run = schedulerJobRunRepository.findById(id)
            .orElseThrow { SchedulerJobNotFoundException() }
        return SchedulerJobRunView.from(run)
    }

    fun trigger(adminId: Long, jobName: String) {
        val job = manualJobRegistry.find(jobName) ?: throw SchedulerJobNotFoundException()
        if (schedulerJobRunRepository.existsByJobNameAndStatus(jobName, SchedulerJobStatus.RUNNING)) {
            throw SchedulerJobAlreadyRunningException()
        }
        adminAuditRecorder.record(
            RecordAdminAuditCommand(
                adminId = adminId,
                action = AdminAuditAction.SCHEDULER_JOB_TRIGGER,
                targetType = AdminAuditTargetType.SCHEDULER_JOB,
                targetId = 0,
                memo = jobName,
            ),
        )
        manualJobExecutor.execute(job)
    }
}
