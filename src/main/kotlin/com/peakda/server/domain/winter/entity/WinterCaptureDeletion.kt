package com.peakda.server.domain.winter.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "winter_capture_deletions")
class WinterCaptureDeletion(
    @Id
    @Column(name = "object_key", columnDefinition = "TEXT")
    val objectKey: String,

    @Column(name = "delete_after", nullable = false)
    val deleteAfter: Instant,
)
