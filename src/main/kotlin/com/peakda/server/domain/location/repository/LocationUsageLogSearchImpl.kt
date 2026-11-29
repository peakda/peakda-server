package com.peakda.server.domain.location.repository

import com.peakda.server.domain.location.entity.LocationServiceType
import com.peakda.server.domain.location.entity.LocationUsageLog
import com.peakda.server.domain.location.entity.QLocationUsageLog
import com.querydsl.jpa.impl.JPAQueryFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.support.PageableUtils
import org.springframework.data.support.PageableExecutionUtils
import java.time.Instant

class LocationUsageLogSearchImpl(
    private val queryFactory: JPAQueryFactory,
) : LocationUsageLogSearch {
    override fun search(
        userIds: Collection<Long>?,
        service: LocationServiceType?,
        from: Instant?,
        to: Instant?,
        pageable: Pageable,
    ): Page<LocationUsageLog> {
        val log = QLocationUsageLog.locationUsageLog
        val filters = listOfNotNull(
            userIds?.let { log.userId.`in`(it) },
            service?.let { log.service.eq(it) },
            from?.let { log.usedAt.goe(it) },
            to?.let { log.usedAt.loe(it) },
        ).toTypedArray()

        val query = queryFactory.selectFrom(log).where(*filters).orderBy(log.id.desc())
        if (pageable.isPaged) {
            query.offset(PageableUtils.getOffsetAsInteger(pageable).toLong()).limit(pageable.pageSize.toLong())
        }

        return PageableExecutionUtils.getPage(query.fetch(), pageable) {
            queryFactory.select(log.id.count()).from(log).where(*filters).fetchOne() ?: 0L
        }
    }
}
