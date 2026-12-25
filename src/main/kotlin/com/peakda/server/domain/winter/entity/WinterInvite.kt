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
    name = "winter_invites",
    uniqueConstraints = [UniqueConstraint(name = "uk_winter_invites_code", columnNames = ["code"])],
)
class WinterInvite(
    @Column(name = "code", nullable = false, columnDefinition = "TEXT")
    val code: String,

    @Column(name = "inviter_id", nullable = false)
    val inviterId: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "mission", nullable = false, columnDefinition = "TEXT")
    val mission: WinterMission,

    @Column(name = "spot_id")
    val spotId: Long?,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant,
) {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    var id: Long? = null
        protected set
}
