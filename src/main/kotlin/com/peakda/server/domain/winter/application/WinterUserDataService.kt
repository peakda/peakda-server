package com.peakda.server.domain.winter.application

import com.peakda.server.domain.winter.entity.WinterCaptureDeletion
import com.peakda.server.domain.winter.repository.WinterBingoBoardRepository
import com.peakda.server.domain.winter.repository.WinterBingoCompletionRepository
import com.peakda.server.domain.winter.repository.WinterInviteAcceptanceRepository
import com.peakda.server.domain.winter.repository.WinterInviteRepository
import com.peakda.server.domain.winter.repository.WinterTestResultRepository
import com.peakda.server.domain.winter.repository.WinterCaptureDeletionRepository
import com.peakda.server.domain.winter.repository.WinterCouponEntryRepository
import com.peakda.server.domain.winter.repository.WinterNextEventConsentRepository
import com.peakda.server.domain.winter.repository.WinterNotificationDispatchRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock

@Service
@Transactional
class WinterUserDataService(
    private val testResultRepository: WinterTestResultRepository,
    private val boardRepository: WinterBingoBoardRepository,
    private val completionRepository: WinterBingoCompletionRepository,
    private val inviteRepository: WinterInviteRepository,
    private val acceptanceRepository: WinterInviteAcceptanceRepository,
    private val entryRepository: WinterCouponEntryRepository,
    private val captureDeletionRepository: WinterCaptureDeletionRepository,
    private val consentRepository: WinterNextEventConsentRepository,
    private val dispatchRepository: WinterNotificationDispatchRepository,
    private val clock: Clock = Clock.systemUTC(),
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
        entryRepository.findByUserId(userId)?.let { entry ->
            entry.captureKey?.let { captureDeletionRepository.save(WinterCaptureDeletion(it, clock.instant())) }
            entryRepository.delete(entry)
        }
        consentRepository.deleteByUserId(userId)
        dispatchRepository.deleteByUserId(userId)
    }
}
