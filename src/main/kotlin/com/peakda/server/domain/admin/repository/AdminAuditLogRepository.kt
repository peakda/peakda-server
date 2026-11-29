package com.peakda.server.domain.admin.repository

import com.peakda.server.domain.admin.entity.AdminAuditLog
import org.springframework.data.jpa.repository.JpaRepository

interface AdminAuditLogRepository : JpaRepository<AdminAuditLog, Long>, AdminAuditLogSearch
