package com.peakda.server.domain.winter.application

import com.peakda.server.domain.notification.application.CreateNotificationCommand
import com.peakda.server.domain.notification.application.NotificationPublisher
import com.peakda.server.domain.notification.application.NotificationService
import com.peakda.server.domain.user.entity.UserStatus
import com.peakda.server.domain.user.repository.UserRepository
import com.peakda.server.domain.winter.entity.WinterMission
import com.peakda.server.domain.winter.entity.WinterNotificationKind
import com.peakda.server.domain.winter.repository.WinterBingoBoardRepository
import com.peakda.server.domain.winter.repository.WinterBingoCompletionRepository
import com.peakda.server.domain.winter.repository.WinterCouponEntryRepository
import com.peakda.server.domain.winter.repository.WinterEventStateRepository
import com.peakda.server.domain.winter.repository.WinterNotificationDispatchRepository
import java.time.Clock
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

/** 마감 안내와 당첨 발표를 대상자 모두에게 한 번씩 보낸다. */
@Service
class WinterNotificationDispatchService(
    private val stateRepository: WinterEventStateRepository,
    private val dispatchRepository: WinterNotificationDispatchRepository,
    private val boardRepository: WinterBingoBoardRepository,
    private val completionRepository: WinterBingoCompletionRepository,
    private val entryRepository: WinterCouponEntryRepository,
    private val userRepository: UserRepository,
    private val notificationService: NotificationService,
    private val notificationPublisher: NotificationPublisher,
    private val notifications: WinterNotifications,
    private val properties: WinterEventProperties,
    transactionManager: PlatformTransactionManager,
    private val clock: Clock = Clock.systemUTC(),
) {
    private val transaction = TransactionTemplate(transactionManager)

    fun hasPending(): Boolean = pendingKinds().isNotEmpty()

    /** @return 보낸 알림 수 */
    fun dispatchPending(): Int = pendingKinds().sumOf(::dispatch)

    private fun pendingKinds(): List<WinterNotificationKind> {
        val state = stateRepository.find()
        val now = clock.instant()
        return buildList {
            if (state.reminderDispatchedAt == null && !now.isBefore(properties.remindAt) && !properties.isEnded(now)) {
                add(WinterNotificationKind.DEADLINE_REMINDER)
            }
            if (state.announced && state.announcementDispatchedAt == null) add(WinterNotificationKind.COUPON_ANNOUNCED)
        }
    }

    private fun dispatch(kind: WinterNotificationKind): Int {
        var cursor = 0L
        var sent = 0
        while (true) {
            val userIds = when (kind) {
                WinterNotificationKind.DEADLINE_REMINDER -> boardRepository.findUserIdsAfter(cursor, PAGE)
                WinterNotificationKind.COUPON_ANNOUNCED -> entryRepository.findUserIdsAfter(cursor, PAGE)
            }
            if (userIds.isEmpty()) break
            val created = transaction.execute {
                val targets = dispatchRepository.insertIfAbsent(kind, targetsOf(kind, userIds))
                notificationService.createAll(commandsOf(kind, targets))
            }.orEmpty()
            notificationPublisher.push(created)
            sent += created.size
            cursor = userIds.last()
        }
        transaction.executeWithoutResult { stateRepository.findForUpdate().markDispatched(kind, clock.instant()) }
        return sent
    }

    private fun targetsOf(kind: WinterNotificationKind, userIds: List<Long>): List<Long> {
        val activeIds = userRepository.findIdsByIdInAndStatus(userIds, UserStatus.ACTIVE)
        if (kind == WinterNotificationKind.COUPON_ANNOUNCED || activeIds.isEmpty()) return activeIds
        return activeIds - entryRepository.findUserIdsIn(activeIds)
    }

    private fun commandsOf(kind: WinterNotificationKind, userIds: List<Long>): List<CreateNotificationCommand> {
        if (userIds.isEmpty()) return emptyList()
        if (kind == WinterNotificationKind.COUPON_ANNOUNCED) return notifications.couponAnnounced(userIds)
        val allClearIds = completionRepository.findUserIdsWithCount(userIds, WinterMission.entries.size.toLong())
        return notifications.deadline(userIds, allClearIds.toSet(), properties.endsAt)
    }

    private companion object {
        val PAGE: Pageable = Pageable.ofSize(500)
    }
}
