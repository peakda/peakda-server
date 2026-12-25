package com.peakda.server.domain.winter.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.time.Instant

@Entity
@Table(
    name = "winter_invite_acceptances",
    uniqueConstraints = [
        UniqueConstraint(name = "uk_winter_invite_acceptances_invite_invitee", columnNames = ["invite_id", "invitee_id"]),
    ],
)
class WinterInviteAcceptance(
    @Column(name = "invite_id", nullable = false)
    val inviteId: Long,

    @Column(name = "invitee_id", nullable = false)
    val inviteeId: Long,

    @Column(name = "accepted_at", nullable = false)
    val acceptedAt: Instant,
) {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    var id: Long? = null
        protected set
}
