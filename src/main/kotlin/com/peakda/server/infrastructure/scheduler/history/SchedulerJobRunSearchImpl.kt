package com.peakda.server.infrastructure.scheduler.history

import com.querydsl.jpa.impl.JPAQueryFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.support.PageableUtils
import org.springframework.data.support.PageableExecutionUtils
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

        val query = queryFactory.selectFrom(run).where(*filters).orderBy(run.id.desc())
        if (pageable.isPaged) {
            query.offset(PageableUtils.getOffsetAsInteger(pageable).toLong()).limit(pageable.pageSize.toLong())
        }

        return PageableExecutionUtils.getPage(query.fetch(), pageable) {
            queryFactory.select(run.id.count()).from(run).where(*filters).fetchOne() ?: 0L
        }
    }
}
