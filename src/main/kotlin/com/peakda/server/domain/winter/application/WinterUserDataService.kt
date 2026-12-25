package com.peakda.server.domain.winter.application

import com.peakda.server.domain.winter.repository.WinterBingoBoardRepository
import com.peakda.server.domain.winter.repository.WinterBingoCompletionRepository
import com.peakda.server.domain.winter.repository.WinterInviteAcceptanceRepository
import com.peakda.server.domain.winter.repository.WinterInviteRepository
import com.peakda.server.domain.winter.repository.WinterTestResultRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class WinterUserDataService(
    private val testResultRepository: WinterTestResultRepository,
    private val boardRepository: WinterBingoBoardRepository,
    private val completionRepository: WinterBingoCompletionRepository,
    private val inviteRepository: WinterInviteRepository,
    private val acceptanceRepository: WinterInviteAcceptanceRepository,
) {

    /** 계정 탈퇴 시 사용. 함께 칸을 채운 친구의 칸은 남기고 연결만 끊는다. */
    fun deleteAllByUser(userId: Long) {
        completionRepository.clearPartner(userId)
        completionRepository.deleteByUserId(userId)
        boardRepository.deleteByUserId(userId)
        testResultRepository.deleteByUserId(userId)
        acceptanceRepository.deleteByInviteeId(userId)
        val inviteIds = inviteRepository.findByInviterId(userId).mapNotNull { it.id }
        if (inviteIds.isNotEmpty()) acceptanceRepository.deleteByInviteIdIn(inviteIds)
        inviteRepository.deleteByInviterId(userId)
    }
}
