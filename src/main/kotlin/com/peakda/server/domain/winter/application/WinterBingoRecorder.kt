package com.peakda.server.domain.winter.application

import com.peakda.server.domain.winter.entity.WinterBingoCompletion
import com.peakda.server.domain.winter.entity.WinterInvite
import com.peakda.server.domain.winter.entity.WinterMission
import com.peakda.server.domain.winter.entity.WinterTogetherRole
import com.peakda.server.domain.winter.repository.WinterBingoBoardRepository
import com.peakda.server.domain.winter.repository.WinterBingoCompletionRepository
import java.time.Instant
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

/** 칸을 채우는 유일한 경로. 사용자별 빙고판 행을 잠가 같은 사람의 동시 요청에서도 줄 완성을 한 번만 알린다. */
@Component
@Transactional
class WinterBingoRecorder(
    private val boardRepository: WinterBingoBoardRepository,
    private val completionRepository: WinterBingoCompletionRepository,
    private val evaluator: WinterMissionEvaluator,
    private val eventPublisher: ApplicationEventPublisher,
) {

    fun start(userId: Long, now: Instant) {
        boardRepository.insertIfAbsent(userId, now)
        boardRepository.findByUserIdInForUpdate(listOf(userId))
        save(userId, evaluator.evaluateAll(userId), now)
    }

    /** 새로 채운 칸만 돌려준다. 빙고를 시작하지 않은 사용자는 시작할 때 소급하므로 건너뛴다. */
    fun fill(userId: Long, missions: Set<WinterMission>, now: Instant): List<WinterMission> {
        if (missions.isEmpty() || boardRepository.findByUserIdInForUpdate(listOf(userId)).isEmpty()) return emptyList()
        val before = completedMissions(userId)
        val added = save(userId, missions, now)
        publishProgress(userId, before, before + added)
        return added
    }

    /** 초대한 사람의 칸이 비어 있을 때만 두 사람을 함께 채운다. */
    fun completeTogether(invite: WinterInvite, inviteeId: Long, now: Instant): Boolean {
        val inviterId = invite.inviterId
        if (completionRepository.existsByUserIdAndMission(inviterId, invite.mission)) return false
        val isNewBoard = boardRepository.insertIfAbsent(inviteeId, now) > 0
        val locked = boardRepository.findByUserIdInForUpdate(listOf(inviterId, inviteeId)).map { it.userId }
        if (isNewBoard) save(inviteeId, evaluator.evaluateAll(inviteeId), now)
        // 잠금을 기다리는 동안 다른 친구가 먼저 완료했을 수 있어 다시 확인한다.
        if (inviterId !in locked || completionRepository.existsByUserIdAndMission(inviterId, invite.mission)) return false

        saveTogether(inviterId, invite.mission, inviteeId, WinterTogetherRole.INVITER, now)
        saveTogether(inviteeId, invite.mission, inviterId, WinterTogetherRole.INVITEE, now)
        eventPublisher.publishEvent(WinterTogetherCompletedEvent(inviterId, inviteeId, invite.mission))
        return true
    }

    private fun saveTogether(userId: Long, mission: WinterMission, partnerId: Long, role: WinterTogetherRole, now: Instant) {
        val before = completedMissions(userId)
        if (mission in before) return
        completionRepository.save(WinterBingoCompletion(userId, mission, now, partnerId, role, noticeSeen = false))
        publishProgress(userId, before, before + mission)
    }

    private fun save(userId: Long, missions: Set<WinterMission>, now: Instant): List<WinterMission> {
        val added = (missions - completedMissions(userId)).sorted()
        completionRepository.saveAll(added.map { WinterBingoCompletion(userId, it, now) })
        return added
    }

    private fun completedMissions(userId: Long): Set<WinterMission> =
        completionRepository.findByUserId(userId).mapTo(mutableSetOf()) { it.mission }

    private fun publishProgress(userId: Long, before: Set<WinterMission>, after: Set<WinterMission>) {
        val firstLine = WinterMission.countLines(before) == 0 && WinterMission.countLines(after) > 0
        val allClear = before.size < WinterMission.entries.size && after.size == WinterMission.entries.size
        if (firstLine || allClear) {
            eventPublisher.publishEvent(WinterBingoProgressedEvent(userId, after.size, firstLine, allClear))
        }
    }
}
