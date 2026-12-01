package com.peakda.server.domain.admin.application

import com.peakda.server.infrastructure.scheduler.history.SchedulerJobRun
import com.peakda.server.infrastructure.scheduler.history.SchedulerJobStatus
import java.time.Instant

/** 잡 실행 이력 한 건. 목록 응답은 [errorStack] 을 내보내지 않고 상세 응답만 내보낸다. */
data class SchedulerJobRunView(
    val id: Long,
    val jobName: String,
    val startedAt: Instant,
    val finishedAt: Instant?,
    val status: SchedulerJobStatus,
    val processedCount: Int?,
    val totalCount: Int?,
    val errorMessage: String?,
    val errorStack: String?,
    val skipReason: String?,
) {
    companion object {
        fun from(run: SchedulerJobRun): SchedulerJobRunView = SchedulerJobRunView(
            id = requireNotNull(run.id),
            jobName = run.jobName,
            startedAt = run.startedAt,
            finishedAt = run.finishedAt,
            status = run.status,
            processedCount = run.processedCount,
            totalCount = run.totalCount,
            errorMessage = run.errorMessage,
            errorStack = run.errorStack,
            skipReason = run.skipReason,
        )
    }
}
