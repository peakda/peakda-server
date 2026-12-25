package com.peakda.server.domain.winter.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "winter_event_state")
class WinterEventState(
    @Id
    @Column(name = "id")
    val id: Long = SINGLE_ID,
) {
    @Column(name = "announced_at")
    var announcedAt: Instant? = null
        protected set

    @Column(name = "announced_by")
    var announcedBy: Long? = null
        protected set

    @Column(name = "announcement_dispatched_at")
    var announcementDispatchedAt: Instant? = null
        protected set

    @Column(name = "reminder_dispatched_at")
    var reminderDispatchedAt: Instant? = null
        protected set

    val announced: Boolean get() = announcedAt != null

    fun announce(adminId: Long, now: Instant) {
        announcedAt = now
        announcedBy = adminId
    }

    fun markDispatched(kind: WinterNotificationKind, now: Instant) {
        when (kind) {
            WinterNotificationKind.DEADLINE_REMINDER -> reminderDispatchedAt = now
            WinterNotificationKind.COUPON_ANNOUNCED -> announcementDispatchedAt = now
        }
    }

    companion object {
        const val SINGLE_ID = 1L
    }
}
