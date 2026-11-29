package com.peakda.server.domain.admin.repository

import com.peakda.server.domain.admin.entity.AdminAuditLog
import com.peakda.server.domain.admin.entity.AdminAuditTargetType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

interface AdminAuditLogSearch {
    /**
     * 대상 종류·대상 id·관리자 id 를 선택 조건으로 감사 로그를 조회한다. 값이 있는 조건만 AND 로 결합한다.
     *
     * 정렬은 항상 id 내림차순이다. 고유한 id 가 첫 정렬 키라 [pageable] 의 Sort 는 결과에 영향이 없어 적용하지 않는다.
     */
    fun search(
        targetType: AdminAuditTargetType?,
        targetId: Long?,
        adminId: Long?,
        pageable: Pageable,
    ): Page<AdminAuditLog>
}
