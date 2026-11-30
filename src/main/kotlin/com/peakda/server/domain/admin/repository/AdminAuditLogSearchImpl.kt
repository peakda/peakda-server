package com.peakda.server.domain.admin.repository

import com.peakda.server.common.persistence.fetchPage
import com.peakda.server.domain.admin.entity.AdminAuditLog
import com.peakda.server.domain.admin.entity.AdminAuditTargetType
import com.peakda.server.domain.admin.entity.QAdminAuditLog
import com.querydsl.jpa.impl.JPAQueryFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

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

        return queryFactory.selectFrom(log).where(*filters).orderBy(log.id.desc())
            .fetchPage(pageable) {
                queryFactory.select(log.id.count()).from(log).where(*filters).fetchOne() ?: 0L
            }
    }
}
