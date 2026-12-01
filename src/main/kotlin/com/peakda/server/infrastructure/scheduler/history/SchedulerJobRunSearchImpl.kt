package com.peakda.server.infrastructure.scheduler.history

import com.peakda.server.common.persistence.fetchPage
import com.querydsl.jpa.impl.JPAQueryFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.Instant

class SchedulerJobRunSearchImpl(
    private val queryFactory: JPAQueryFactory,
) : SchedulerJobRunSearch {
    override fun findRuns(
        jobName: String?,
        status: SchedulerJobStatus?,
        since: Instant?,
        pageable: Pageable,
    ): Page<SchedulerJobRun> {
        val run = QSchedulerJobRun.schedulerJobRun
        val filters = listOfNotNull(
            jobName?.let { run.jobName.eq(it) },
            status?.let { run.status.eq(it) },
            since?.let { run.startedAt.goe(it) },
        ).toTypedArray()

        return queryFactory.selectFrom(run).where(*filters).orderBy(run.id.desc())
            .fetchPage(pageable) {
                queryFactory.select(run.id.count()).from(run).where(*filters).fetchOne() ?: 0L
            }
    }
}
