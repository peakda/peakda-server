package com.peakda.server.domain.winter.application

import com.peakda.server.domain.user.entity.UserStatus
import com.peakda.server.domain.user.repository.UserRepository
import com.peakda.server.domain.winter.entity.WinterMission
import com.peakda.server.domain.winter.exception.WinterBingoNotStartedException
import com.peakda.server.domain.winter.exception.WinterEventEndedException
import com.peakda.server.domain.winter.repository.WinterBingoBoardRepository
import com.peakda.server.domain.winter.repository.WinterBingoCompletionRepository
import com.peakda.server.domain.winter.repository.WinterInviteRepository
import com.peakda.server.domain.winter.repository.WinterTestResultRepository
import java.time.Clock
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class WinterBingoService(
    private val boardRepository: WinterBingoBoardRepository,
    private val completionRepository: WinterBingoCompletionRepository,
    private val inviteRepository: WinterInviteRepository,
    private val testResultRepository: WinterTestResultRepository,
    private val userRepository: UserRepository,
    private val recorder: WinterBingoRecorder,
    private val properties: WinterEventProperties,
    private val clock: Clock = Clock.systemUTC(),
) {

    fun start(userId: Long): WinterBingoView {
        val now = clock.instant()
        if (!properties.isEnded(now)) recorder.start(userId, now)
        return get(userId) ?: throw WinterEventEndedException()
    }

    @Transactional(readOnly = true)
    fun get(userId: Long): WinterBingoView? {
        val board = boardRepository.findByUserId(userId) ?: return null
        val completions = completionRepository.findByUserId(userId).sortedWith(compareBy({ it.completedAt }, { it.mission }))
        val completed = completions.map { it.mission }.toSet()
        val partners = partnersOf(completions.mapNotNull { it.partnerUserId })
        return WinterBingoView(
            startedAt = board.startedAt,
            endsAt = properties.endsAt,
            completed = completions.map {
                WinterBingoView.CompletedMission(
                    mission = it.mission,
                    completedAt = it.completedAt,
                    partner = it.togetherRole?.let { _ -> partners[it.partnerUserId] ?: WinterBingoView.Partner(null, null) },
                )
            },
            waiting = (inviteRepository.findByInviterId(userId).map { it.mission }.toSet() - completed).sorted(),
            seenLineCount = board.seenLineCount,
            togetherNotice = completions.firstOrNull { !it.noticeSeen }?.let {
                WinterBingoView.TogetherNotice(it.mission, requireNotNull(it.togetherRole))
            },
        )
    }

    fun markNoticesSeen(userId: Long, seenLineCount: Int?, togetherMission: WinterMission?): WinterBingoView {
        val board = boardRepository.findByUserIdInForUpdate(listOf(userId)).singleOrNull() ?: throw WinterBingoNotStartedException()
        if (seenLineCount != null) {
            val completed = completionRepository.findByUserId(userId).map { it.mission }.toSet()
            board.seenLineCount = maxOf(board.seenLineCount, minOf(seenLineCount, WinterMission.countLines(completed)))
        }
        togetherMission
            ?.let { completionRepository.findByUserIdAndMission(userId, it) }
            ?.let { it.noticeSeen = true }
        return requireNotNull(get(userId))
    }

    private fun partnersOf(userIds: List<Long>): Map<Long, WinterBingoView.Partner> {
        if (userIds.isEmpty()) return emptyMap()
        val types = testResultRepository.findByUserIdIn(userIds).associate { it.userId to it.winterType }
        return userRepository.findAllById(userIds)
            .filter { it.status == UserStatus.ACTIVE }
            .associate { user ->
                val id = requireNotNull(user.id)
                id to WinterBingoView.Partner(user.nickname, types[id])
            }
    }
}
