package com.peakda.server.domain.location.repository

import com.peakda.server.domain.location.entity.LocationUsageLog
import org.springframework.data.jpa.repository.JpaRepository

interface LocationUsageLogRepository : JpaRepository<LocationUsageLog, Long>, LocationUsageLogSearch
