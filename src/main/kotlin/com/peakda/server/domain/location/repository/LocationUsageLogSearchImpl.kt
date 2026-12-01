package com.peakda.server.domain.location.repository

import com.peakda.server.common.persistence.fetchPage
import com.peakda.server.domain.location.entity.LocationServiceType
import com.peakda.server.domain.location.entity.LocationUsageLog
import com.peakda.server.domain.location.entity.QLocationUsageLog
import com.querydsl.jpa.impl.JPAQueryFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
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

        return queryFactory.selectFrom(log).where(*filters).orderBy(log.id.desc())
            .fetchPage(pageable) {
                queryFactory.select(log.id.count()).from(log).where(*filters).fetchOne() ?: 0L
            }
    }
}
