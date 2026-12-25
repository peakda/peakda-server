package com.peakda.server.domain.winter.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.time.Instant

@Entity
@Table(
    name = "winter_bingo_completions",
    uniqueConstraints = [
        UniqueConstraint(name = "uk_winter_bingo_completions_user_mission", columnNames = ["user_id", "mission"]),
    ],
)
class WinterBingoCompletion(
    @Column(name = "user_id", nullable = false)
    val userId: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "mission", nullable = false, columnDefinition = "TEXT")
    val mission: WinterMission,

    @Column(name = "completed_at", nullable = false)
    val completedAt: Instant,

    @Column(name = "partner_user_id")
    val partnerUserId: Long? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "together_role", columnDefinition = "TEXT")
    val togetherRole: WinterTogetherRole? = null,

    @Column(name = "notice_seen", nullable = false)
    var noticeSeen: Boolean = true,
) {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    var id: Long? = null
        protected set
}
