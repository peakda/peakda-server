package com.peakda.server.domain.winter.application

import com.peakda.server.domain.auth.session.repository.AuthSessionRepository
import com.peakda.server.domain.spot.repository.SpotFavoriteRepository
import com.peakda.server.domain.winter.entity.WinterInvite
import com.peakda.server.domain.winter.entity.WinterMission
import com.peakda.server.domain.winter.repository.WinterInviteAcceptanceRepository
import com.peakda.server.domain.winter.repository.WinterInviteRepository
import com.peakda.server.domain.winter.repository.WinterTestResultRepository
import java.time.Instant
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** 초대한 사람과 초대받은 친구가 조건을 모두 채웠는지 판정해 함께 칸을 완료한다. */
@Service
@Transactional
class WinterTogetherService(
    private val inviteRepository: WinterInviteRepository,
    private val acceptanceRepository: WinterInviteAcceptanceRepository,
    private val testResultRepository: WinterTestResultRepository,
    private val spotFavoriteRepository: SpotFavoriteRepository,
    private val authSessionRepository: AuthSessionRepository,
    private val recorder: WinterBingoRecorder,
    private val properties: WinterEventProperties,
) {

    fun accept(invite: WinterInvite, inviteeId: Long, now: Instant): Boolean {
        if (properties.isEnded(now) || invite.inviterId == inviteeId) return false
        acceptanceRepository.insertIfAbsent(requireNotNull(invite.id), inviteeId, now)
        return completeIfReady(invite, inviteeId, now)
    }

    fun onTestResultSaved(userId: Long, now: Instant): Boolean {
        if (properties.isEnded(now)) return false
        val asInvitee = acceptanceRepository.findAcceptedInvites(userId, WinterMission.TOGETHER_TEST)
            .map { completeIfReady(it, userId, now) }
        val asInviter = inviteRepository.findByInviterIdAndMissionAndSpotId(userId, WinterMission.TOGETHER_TEST, null)
            ?.let { invite ->
                acceptanceRepository.findByInviteIdInOrderByAcceptedAtAscIdAsc(listOf(requireNotNull(invite.id)))
                    .any { completeIfReady(invite, it.inviteeId, now) }
            } ?: false
        return asInvitee.any { it } || asInviter
    }

    fun onFavoriteAdded(userId: Long, spotId: Long, now: Instant) {
        if (properties.isEnded(now)) return
        acceptanceRepository.findAcceptedInvites(userId, WinterMission.TOGETHER_RECOMMEND)
            .filter { it.spotId == spotId }
            .forEach { completeIfReady(it, userId, now) }
    }

    private fun completeIfReady(invite: WinterInvite, inviteeId: Long, now: Instant): Boolean {
        val ready = when (invite.mission) {
            WinterMission.TOGETHER_TEST ->
                testResultRepository.findByUserIdIn(listOf(invite.inviterId, inviteeId)).size == 2
            WinterMission.TOGETHER_RECOMMEND ->
                spotFavoriteRepository.findByUserIdAndSpotId(inviteeId, requireNotNull(invite.spotId)) != null
            else -> false
        }
        if (!ready || sharesDevice(invite.inviterId, inviteeId)) return false
        return recorder.completeTogether(invite, inviteeId, now)
    }

    private fun sharesDevice(inviterId: Long, inviteeId: Long): Boolean {
        val inviterDevices = authSessionRepository.findByUserId(inviterId).mapTo(mutableSetOf()) { it.deviceId }
        return authSessionRepository.findByUserId(inviteeId).any { it.deviceId in inviterDevices }
    }
}
