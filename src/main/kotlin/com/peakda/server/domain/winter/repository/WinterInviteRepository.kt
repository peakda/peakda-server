package com.peakda.server.domain.winter.repository

import com.peakda.server.domain.winter.entity.WinterInvite
import com.peakda.server.domain.winter.entity.WinterMission
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface WinterInviteRepository : JpaRepository<WinterInvite, Long> {
    fun findByCode(code: String): WinterInvite?
    fun findByInviterId(inviterId: Long): List<WinterInvite>
    fun findByInviterIdAndMissionAndSpotId(inviterId: Long, mission: WinterMission, spotId: Long?): WinterInvite?
    fun deleteByInviterId(inviterId: Long)

    @Modifying(flushAutomatically = true)
    @Query(
        value = """
            INSERT INTO winter_invites (code, inviter_id, mission, spot_id, created_at)
            VALUES (:code, :inviterId, :mission, :spotId, now())
            ON CONFLICT (inviter_id, mission, COALESCE(spot_id, 0)) DO NOTHING
        """,
        nativeQuery = true,
    )
    fun insertIfAbsent(code: String, inviterId: Long, mission: String, spotId: Long?): Int
}
