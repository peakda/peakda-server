package com.peakda.server.domain.winter.application

import com.peakda.server.domain.winter.entity.WinterMission
import com.peakda.server.domain.winter.repository.WinterInviteRepository
import com.peakda.server.domain.winter.repository.WinterTestResultRepository
import java.time.Clock
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class WinterTestResultService(
    private val testResultRepository: WinterTestResultRepository,
    private val inviteRepository: WinterInviteRepository,
    private val togetherService: WinterTogetherService,
    private val recorder: WinterBingoRecorder,
    private val bingoService: WinterBingoService,
    private val properties: WinterEventProperties,
    private val clock: Clock = Clock.systemUTC(),
) {

    fun save(command: SaveWinterTestResultCommand): WinterTestResultView {
        val now = clock.instant()
        val type = command.winterType.name
        // 기기 시계가 빠르면 이후의 새 결과가 덮지 못하므로 서버 시각을 넘지 않게 한다.
        when (val testedAt = command.testedAt?.coerceAtMost(now)) {
            null -> testResultRepository.insertIfAbsent(command.userId, type, now)
            else -> testResultRepository.upsertIfNewer(command.userId, type, testedAt)
        }

        if (!properties.isEnded(now)) recorder.fill(command.userId, setOf(WinterMission.WINTER_TEST), now)
        val invited = command.inviteCode?.let(inviteRepository::findByCode)
            ?.let { togetherService.accept(it, command.userId, now) } ?: false
        val waited = togetherService.onTestResultSaved(command.userId, now)

        val saved = requireNotNull(testResultRepository.findByUserId(command.userId))
        return WinterTestResultView(saved.winterType, saved.testedAt, invited || waited, bingoService.get(command.userId))
    }
}
