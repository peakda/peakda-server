package com.peakda.server.domain.winter.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

/** 이미 동의한 사람이 본 문구를 확인할 수 있어야 하므로 고치지 않고 새 버전을 쌓는다. */
@Entity
@Table(name = "winter_consent_texts")
class WinterConsentText(
    @Id
    @Column(name = "version")
    val version: Int,

    @Column(name = "title", nullable = false, updatable = false, columnDefinition = "TEXT")
    val title: String,

    @Column(name = "body", nullable = false, updatable = false, columnDefinition = "TEXT")
    val body: String,

    @Column(name = "created_by", updatable = false)
    val createdBy: Long?,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant,
) {
    val label: String get() = "$LABEL_PREFIX$version"

    companion object {
        private const val LABEL_PREFIX = "v"

        fun versionOf(label: String): Int? =
            label.takeIf { it.startsWith(LABEL_PREFIX) }?.removePrefix(LABEL_PREFIX)?.toIntOrNull()
    }
}
