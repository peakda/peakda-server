package com.peakda.server.domain.winter.repository

import com.peakda.server.domain.winter.entity.WinterConsentText
import org.springframework.data.jpa.repository.JpaRepository

interface WinterConsentTextRepository : JpaRepository<WinterConsentText, Int> {

    fun findFirstByOrderByVersionDesc(): WinterConsentText
}
