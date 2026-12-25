package com.peakda.server.domain.winter.repository

import com.peakda.server.domain.winter.entity.WinterInvite
import com.peakda.server.domain.winter.entity.WinterInviteAcceptance
import com.peakda.server.domain.winter.entity.WinterMission
import java.time.Instant
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface WinterInviteAcceptanceRepository : JpaRepository<WinterInviteAcceptance, Long> {
    fun findByInviteIdInOrderByAcceptedAtAscIdAsc(inviteIds: Collection<Long>): List<WinterInviteAcceptance>
    fun deleteByInviteeId(inviteeId: Long)
    fun deleteByInviteIdIn(inviteIds: Collection<Long>)

    @Query(
        """
            SELECT i FROM WinterInvite i, WinterInviteAcceptance a
            WHERE a.inviteId = i.id
              AND a.inviteeId = :inviteeId
              AND i.mission = :mission
            ORDER BY a.acceptedAt, a.id
        """,
    )
    fun findAcceptedInvites(inviteeId: Long, mission: WinterMission): List<WinterInvite>

    @Modifying(flushAutomatically = true)
    @Query(
        value = """
            INSERT INTO winter_invite_acceptances (invite_id, invitee_id, accepted_at)
            VALUES (:inviteId, :inviteeId, :acceptedAt)
            ON CONFLICT (invite_id, invitee_id) DO NOTHING
        """,
        nativeQuery = true,
    )
    fun insertIfAbsent(inviteId: Long, inviteeId: Long, acceptedAt: Instant): Int
}
