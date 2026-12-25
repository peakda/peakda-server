package com.peakda.server.domain.winter.repository

import com.peakda.server.domain.winter.entity.WinterCaptureDeletion
import java.time.Instant
import org.springframework.data.jpa.repository.JpaRepository

interface WinterCaptureDeletionRepository : JpaRepository<WinterCaptureDeletion, String> {
    fun existsByDeleteAfterLessThanEqual(now: Instant): Boolean
    fun findTop100ByDeleteAfterLessThanEqualOrderByDeleteAfter(now: Instant): List<WinterCaptureDeletion>
}
