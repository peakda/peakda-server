package com.peakda.server.domain.winter.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "winter_next_event_consents")
class WinterNextEventConsent(
    @Id
    @Column(name = "user_id")
    val userId: Long,

    @Column(name = "agreed", nullable = false)
    val agreed: Boolean,

    @Column(name = "consent_version", nullable = false, columnDefinition = "TEXT")
    val consentVersion: String,

    @Column(name = "changed_at", nullable = false)
    val changedAt: Instant,
)
