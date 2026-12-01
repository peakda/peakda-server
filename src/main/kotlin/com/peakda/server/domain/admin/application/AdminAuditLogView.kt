package com.peakda.server.domain.admin.application

import com.peakda.server.domain.admin.entity.AdminAuditAction
import com.peakda.server.domain.admin.entity.AdminAuditLog
import com.peakda.server.domain.admin.entity.AdminAuditTargetType
import java.time.Instant

/** 감사 로그 목록의 한 행. 감사자 닉네임은 사용자 도메인에서 따로 배치 조회해 붙인다. */
data class AdminAuditLogView(
    val id: Long,
    val adminId: Long,
    val adminNickname: String?,
    val action: AdminAuditAction,
    val targetType: AdminAuditTargetType,
    val targetId: Long,
    val memo: String?,
    val createdAt: Instant,
) {
    companion object {
        fun from(auditLog: AdminAuditLog, adminNickname: String?): AdminAuditLogView = AdminAuditLogView(
            id = requireNotNull(auditLog.id),
            adminId = auditLog.adminId,
            adminNickname = adminNickname,
            action = auditLog.action,
            targetType = auditLog.targetType,
            targetId = auditLog.targetId,
            memo = auditLog.memo,
            createdAt = auditLog.createdAt,
        )
    }
}
