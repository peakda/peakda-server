package com.peakda.server.domain.winter.repository

import com.peakda.server.domain.winter.entity.WinterNextEventConsent
import org.springframework.data.jpa.repository.JpaRepository

interface WinterNextEventConsentRepository : JpaRepository<WinterNextEventConsent, Long> {
    fun deleteByUserId(userId: Long)
}
