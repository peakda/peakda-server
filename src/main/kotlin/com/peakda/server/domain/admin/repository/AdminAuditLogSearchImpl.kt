package com.peakda.server.domain.admin.repository

import com.peakda.server.domain.admin.entity.AdminAuditLog
import com.peakda.server.domain.admin.entity.AdminAuditTargetType
import com.peakda.server.domain.admin.entity.QAdminAuditLog
import com.querydsl.jpa.impl.JPAQueryFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.support.PageableUtils
import org.springframework.data.support.PageableExecutionUtils

class AdminAuditLogSearchImpl(
    private val queryFactory: JPAQueryFactory,
) : AdminAuditLogSearch {
    override fun search(
        targetType: AdminAuditTargetType?,
        targetId: Long?,
        adminId: Long?,
        pageable: Pageable,
    ): Page<AdminAuditLog> {
        val log = QAdminAuditLog.adminAuditLog
        val filters = listOfNotNull(
            targetType?.let { log.targetType.eq(it) },
            targetId?.let { log.targetId.eq(it) },
            adminId?.let { log.adminId.eq(it) },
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
