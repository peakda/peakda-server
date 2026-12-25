package com.peakda.server.domain.winter.application

import com.peakda.server.common.storage.PrivateObjectStorage
import com.peakda.server.domain.admin.application.AdminAuditRecorder
import com.peakda.server.domain.admin.application.RecordAdminAuditCommand
import com.peakda.server.domain.admin.entity.AdminAuditAction
import com.peakda.server.domain.admin.entity.AdminAuditTargetType
import com.peakda.server.domain.user.repository.UserRepository
import com.peakda.server.domain.winter.entity.WinterCouponEntry
import com.peakda.server.domain.winter.entity.WinterCouponReviewStatus
import com.peakda.server.domain.winter.entity.WinterEventState
import com.peakda.server.domain.winter.exception.WinterCouponAlreadyAnnouncedException
import com.peakda.server.domain.winter.exception.WinterCouponDrawNotReadyException
import com.peakda.server.domain.winter.exception.WinterCouponEntryChangedException
import com.peakda.server.domain.winter.exception.WinterCouponEntryNotFoundException
import com.peakda.server.domain.winter.exception.WinterCouponNotWinnerException
import com.peakda.server.domain.winter.exception.WinterCouponUnavailableException
import com.peakda.server.domain.winter.repository.WinterCouponEntryRepository
import com.peakda.server.domain.winter.repository.WinterEventStateRepository
import java.security.SecureRandom
import java.time.Clock
import java.time.Instant
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** 응모 확인·추첨·발표·발송 기록. 감사 로그 memo 에는 아이디와 번호를 남기지 않는다. */
@Service
@Transactional
class WinterCouponAdminService(
    private val entryRepository: WinterCouponEntryRepository,
    private val stateRepository: WinterEventStateRepository,
    private val userRepository: UserRepository,
    private val privateStorage: PrivateObjectStorage,
    private val adminAuditRecorder: AdminAuditRecorder,
    private val properties: WinterEventProperties,
    private val clock: Clock = Clock.systemUTC(),
) {

    @Transactional(readOnly = true)
    fun overview(): WinterCouponOverview = overview(stateRepository.find())

    @Transactional(readOnly = true)
    fun list(filter: WinterCouponEntryFilter, pageable: Pageable): Page<WinterCouponEntryAdminView> {
        val entries = when (filter) {
            WinterCouponEntryFilter.ALL -> entryRepository.findAll(pageable)
            WinterCouponEntryFilter.CHECKING -> entryRepository.findByReviewStatus(WinterCouponReviewStatus.CHECKING, pageable)
            WinterCouponEntryFilter.CONFIRMED -> entryRepository.findByReviewStatus(WinterCouponReviewStatus.CONFIRMED, pageable)
            WinterCouponEntryFilter.EXCLUDED -> entryRepository.findByReviewStatus(WinterCouponReviewStatus.EXCLUDED, pageable)
            WinterCouponEntryFilter.WINNER -> entryRepository.findByWinnerTrue(pageable)
        }
        val nicknames = userRepository.findAllById(entries.content.map { it.userId }).associate { it.id to it.nickname }
        return entries.map { toView(it, nicknames[it.userId]) }
    }

    @Transactional(readOnly = true)
    fun captureUrl(id: Long): String {
        if (!privateStorage.available) throw WinterCouponUnavailableException()
        val key = find(id).captureKey ?: throw WinterCouponEntryNotFoundException()
        return privateStorage.presignedGetUrl(key)
    }

    /** [seenSubmittedAt] 뒤에 응모자가 내용을 바꿨으면 거절해, 보지 않은 캡처가 확인 완료되지 않게 한다. */
    fun review(adminId: Long, id: Long, status: WinterCouponReviewStatus, seenSubmittedAt: Instant): WinterCouponEntryAdminView {
        requireNotAnnounced(stateRepository.findForUpdate())
        val entry = find(id)
        if (entry.submittedAt != seenSubmittedAt) throw WinterCouponEntryChangedException()
        entry.review(status)
        record(adminId, AdminAuditAction.WINTER_COUPON_REVIEW, id, status.name)
        return toView(entry)
    }

    /** 이미 뽑은 사람은 그대로 두고 [winnerCount] 명이 될 때까지 확인 완료한 응모에서 무작위로 채운다. */
    fun draw(adminId: Long, winnerCount: Int): WinterCouponOverview {
        val state = stateRepository.findForUpdate()
        requireNotAnnounced(state)
        requireReviewed()
        val current = entryRepository.countByWinnerTrue()
        if (winnerCount < current) throw WinterCouponDrawNotReadyException()
        val drawn = entryRepository.findNonWinnerIds(WinterCouponReviewStatus.CONFIRMED)
            .shuffled(SecureRandom())
            .take((winnerCount - current).toInt())
        entryRepository.findAllById(drawn).forEach { it.win() }
        entryRepository.flush()
        record(adminId, AdminAuditAction.WINTER_COUPON_DRAW, 0, "${drawn.size}명 추가")
        return overview(state)
    }

    fun announce(adminId: Long): WinterCouponOverview {
        val state = stateRepository.findForUpdate()
        requireNotAnnounced(state)
        requireReviewed()
        val winnerCount = entryRepository.countByWinnerTrue()
        if (winnerCount == 0L) throw WinterCouponDrawNotReadyException()
        state.announce(adminId, clock.instant())
        record(adminId, AdminAuditAction.WINTER_COUPON_ANNOUNCE, 0, "당첨 ${winnerCount}명")
        return overview(state)
    }

    fun markCouponSent(adminId: Long, id: Long, sent: Boolean): WinterCouponEntryAdminView {
        val state = stateRepository.findForUpdate()
        val entry = find(id)
        if (!state.announced || !entry.winner) throw WinterCouponNotWinnerException()
        entry.markCouponSent(if (sent) entry.couponSentAt ?: clock.instant() else null)
        record(adminId, AdminAuditAction.WINTER_COUPON_SENT, id, if (sent) "발송 완료" else "발송 취소")
        return toView(entry)
    }

    private fun requireNotAnnounced(state: WinterEventState) {
        if (state.announced) throw WinterCouponAlreadyAnnouncedException()
    }

    /** 응모자가 더는 고칠 수 없고 확인하지 않은 응모도 없어야 추첨이 공정하다. */
    private fun requireReviewed() {
        val hasUnreviewed = entryRepository.countByReviewStatus(WinterCouponReviewStatus.CHECKING) > 0
        if (!properties.isEnded(clock.instant()) || hasUnreviewed) throw WinterCouponDrawNotReadyException()
    }

    private fun find(id: Long): WinterCouponEntry =
        entryRepository.findById(id).orElseThrow { WinterCouponEntryNotFoundException() }

    private fun toView(entry: WinterCouponEntry, nickname: String? = userRepository.findById(entry.userId).orElse(null)?.nickname) =
        WinterCouponEntryAdminView(
            id = requireNotNull(entry.id),
            userId = entry.userId,
            nickname = nickname,
            instagramId = entry.instagramId,
            // 쿠폰을 보낼 당첨자의 번호만 전부 보여 준다.
            phone = if (entry.winner) entry.phone else entry.maskedPhone,
            reviewStatus = entry.reviewStatus,
            winner = entry.winner,
            submittedAt = entry.submittedAt,
            couponSentAt = entry.couponSentAt,
            purgedAt = entry.purgedAt,
        )

    private fun overview(state: WinterEventState) = WinterCouponOverview(
        endsAt = properties.endsAt,
        checkingCount = entryRepository.countByReviewStatus(WinterCouponReviewStatus.CHECKING),
        confirmedCount = entryRepository.countByReviewStatus(WinterCouponReviewStatus.CONFIRMED),
        excludedCount = entryRepository.countByReviewStatus(WinterCouponReviewStatus.EXCLUDED),
        winnerCount = entryRepository.countByWinnerTrue(),
        sentCount = entryRepository.countByCouponSentAtIsNotNull(),
        announcedAt = state.announcedAt,
        purgeAt = state.announcedAt?.let(properties::couponPurgeAt),
    )

    private fun record(adminId: Long, action: AdminAuditAction, targetId: Long, memo: String) {
        adminAuditRecorder.record(
            RecordAdminAuditCommand(adminId, action, AdminAuditTargetType.WINTER_COUPON, targetId, memo),
        )
    }
}
