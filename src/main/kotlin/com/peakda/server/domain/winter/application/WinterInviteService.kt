package com.peakda.server.domain.winter.application

import com.peakda.server.domain.spot.application.WinterSpotService
import com.peakda.server.domain.spot.repository.SpotRepository
import com.peakda.server.domain.user.entity.UserStatus
import com.peakda.server.domain.user.repository.UserRepository
import com.peakda.server.domain.winter.entity.WinterInvite
import com.peakda.server.domain.winter.entity.WinterMission
import com.peakda.server.domain.winter.exception.WinterBingoNotStartedException
import com.peakda.server.domain.winter.exception.WinterEventEndedException
import com.peakda.server.domain.winter.exception.WinterInviteInvalidException
import com.peakda.server.domain.winter.exception.WinterInviteNotFoundException
import com.peakda.server.domain.winter.repository.WinterBingoBoardRepository
import com.peakda.server.domain.winter.repository.WinterInviteRepository
import com.peakda.server.domain.winter.repository.WinterTestResultRepository
import java.security.SecureRandom
import java.time.Clock
import java.util.Base64
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class WinterInviteService(
    private val inviteRepository: WinterInviteRepository,
    private val boardRepository: WinterBingoBoardRepository,
    private val testResultRepository: WinterTestResultRepository,
    private val spotRepository: SpotRepository,
    private val winterSpotService: WinterSpotService,
    private val userRepository: UserRepository,
    private val togetherService: WinterTogetherService,
    private val bingoService: WinterBingoService,
    private val properties: WinterEventProperties,
    private val clock: Clock = Clock.systemUTC(),
) {

    fun issue(inviterId: Long, mission: WinterMission, spotId: Long?): WinterInvite {
        if (properties.isEnded(clock.instant())) throw WinterEventEndedException()
        val invitedSpotId = when (mission) {
            WinterMission.TOGETHER_TEST -> null
            WinterMission.TOGETHER_RECOMMEND -> spotId?.takeIf(::isVisibleWinterSpot) ?: throw WinterInviteInvalidException()
            else -> throw WinterInviteInvalidException()
        }
        boardRepository.findByUserId(inviterId) ?: throw WinterBingoNotStartedException()
        inviteRepository.insertIfAbsent(newCode(), inviterId, mission.name, invitedSpotId)
        return requireNotNull(inviteRepository.findByInviterIdAndMissionAndSpotId(inviterId, mission, invitedSpotId))
    }

    @Transactional(readOnly = true)
    fun get(code: String): WinterInviteView {
        val invite = inviteRepository.findByCode(code) ?: throw WinterInviteNotFoundException()
        val inviter = userRepository.findById(invite.inviterId).orElse(null)?.takeIf { it.status == UserStatus.ACTIVE }
            ?: throw WinterInviteNotFoundException()
        return WinterInviteView(
            mission = invite.mission,
            inviterNickname = inviter.nickname,
            inviterWinterType = testResultRepository.findByUserId(invite.inviterId)?.winterType,
            spot = invite.spotId?.let { spotRepository.findById(it).orElse(null) }
                ?.let { WinterInviteView.InvitedSpot(requireNotNull(it.id), it.name, it.address) },
        )
    }

    fun accept(code: String, inviteeId: Long): WinterInviteAcceptView {
        val now = clock.instant()
        if (properties.isEnded(now)) throw WinterEventEndedException()
        val invite = inviteRepository.findByCode(code) ?: throw WinterInviteNotFoundException()
        val completed = togetherService.accept(invite, inviteeId, now)
        return WinterInviteAcceptView(completed, bingoService.get(inviteeId))
    }

    private fun isVisibleWinterSpot(spotId: Long): Boolean =
        winterSpotService.categoriesOf(spotId).isNotEmpty() && spotRepository.findById(spotId).orElse(null)?.visible == true

    private fun newCode(): String {
        val bytes = ByteArray(CODE_BYTES).also(random::nextBytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private companion object {
        const val CODE_BYTES = 16
        val random = SecureRandom()
    }
}
