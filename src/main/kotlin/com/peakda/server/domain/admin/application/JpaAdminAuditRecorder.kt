package com.peakda.server.domain.admin.application

import com.peakda.server.domain.admin.entity.AdminAuditLog
import com.peakda.server.domain.admin.repository.AdminAuditLogRepository
import org.springframework.stereotype.Component

/** [AdminAuditRecorder] 의 JPA 구현. 호출한 트랜잭션이 있으면 그 안에서, 없으면 저장 즉시 커밋으로 감사 로그 행을 남긴다. */
@Component
class JpaAdminAuditRecorder(
    private val repository: AdminAuditLogRepository,
) : AdminAuditRecorder {
    override fun record(command: RecordAdminAuditCommand) {
        repository.save(
            AdminAuditLog(
                adminId = command.adminId,
                action = command.action,
                targetType = command.targetType,
                targetId = command.targetId,
                memo = command.memo,
            ),
        )
    }
}
