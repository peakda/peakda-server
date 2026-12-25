package com.peakda.server.domain.notification.application

import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.notification.entity.Notification
import com.peakda.server.domain.notification.entity.NotificationLinkType
import com.peakda.server.domain.notification.entity.NotificationType
import com.peakda.server.domain.notification.repository.DeviceTokenRepository
import com.peakda.server.domain.notification.repository.FlowerAlertSubscriptionRepository
import com.peakda.server.domain.notification.repository.NotificationRepository
import com.peakda.server.domain.spot.application.SpotRecordPublishedEvent
import com.peakda.server.domain.spot.repository.PlantRepository
import com.peakda.server.domain.user.entity.UserStatus
import com.peakda.server.domain.user.repository.BlockRepository
import com.peakda.server.domain.user.repository.UserRepository
import com.peakda.server.infrastructure.push.PushPayload
import com.peakda.server.infrastructure.push.PushSender
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Service
class FlowerAlertDispatchService(
    private val plantRepository: PlantRepository,
    private val blockRepository: BlockRepository,
    private val userRepository: UserRepository,
    private val subscriptionRepository: FlowerAlertSubscriptionRepository,
    private val notificationRepository: NotificationRepository,
    private val deviceTokenRepository: DeviceTokenRepository,
    private val pushSender: PushSender,
    transactionManager: PlatformTransactionManager,
    private val clock: Clock = Clock.system(KST),
) {
    private val transactionTemplate = TransactionTemplate(transactionManager)

    fun dispatch(event: SpotRecordPublishedEvent): Int {
        val today = LocalDate.now(clock)
        if (event.visitedDate.isBefore(today.minusDays(RECENT_VISIT_DAYS)) || event.visitedDate.isAfter(today)) return 0
        val flowers = plantRepository.findAllById(event.plantIds).mapNotNull { it.collectionFlower }.distinct()
        if (flowers.isEmpty()) return 0

        val excludedUserIds = (blockRepository.findBlockerIdsByBlockedId(event.authorId) + event.authorId).toLongArray()
        return flowers.sumOf { flower ->
            runCatching { dispatchFlower(flower, event.recordId, excludedUserIds) }
                .onFailure { log.error("꽃 소식 알림 발송 실패 flower={} recordId={}", flower, event.recordId, it) }
                .getOrDefault(0)
        }
    }

    private fun dispatchFlower(flower: CollectionFlower, recordId: Long, excludedUserIds: LongArray): Int {
        var sent = 0
        var afterId = 0L
        while (true) {
            val page = transactionTemplate.execute { claimAndRecord(flower, recordId, excludedUserIds, afterId) } ?: return sent
            push(page.notifications)
            sent += page.notifications.size
            if (page.claimedCount < PAGE_SIZE) return sent
            afterId = page.lastSubscriptionId
        }
    }

    private fun claimAndRecord(flower: CollectionFlower, recordId: Long, excludedUserIds: LongArray, afterId: Long): ClaimedPage? {
        val now = Instant.now(clock)
        val due = subscriptionRepository.lockDue(flower.name, afterId, excludedUserIds, now.minus(RENOTIFY_AFTER), PAGE_SIZE)
        if (due.isEmpty()) return null
        subscriptionRepository.markNotified(due.map { requireNotNull(it.id) }, now)
        val activeUserIds = userRepository.findIdsByIdInAndStatus(due.map { it.userId }, UserStatus.ACTIVE)
        val notifications = notificationRepository.saveAll(
            activeUserIds.map { userId ->
                Notification(
                    recipientId = userId,
                    type = NotificationType.FLOWER,
                    title = FlowerAlertMessage.title(flower),
                    body = FlowerAlertMessage.body(flower),
                    linkType = NotificationLinkType.INTERNAL,
                    targetId = recordId,
                )
            },
        )
        return ClaimedPage(notifications, due.size, requireNotNull(due.last().id))
    }

    private class ClaimedPage(val notifications: List<Notification>, val claimedCount: Int, val lastSubscriptionId: Long)

    private fun push(notifications: List<Notification>) {
        if (notifications.isEmpty()) return
        val notificationByUserId = notifications.associateBy { it.recipientId }
        deviceTokenRepository.findByUserIdIn(notificationByUserId.keys).groupBy { it.userId }.forEach { (userId, tokens) ->
            val notification = notificationByUserId[userId] ?: return@forEach
            pushSender.send(
                tokens,
                PushPayload(
                    title = notification.title,
                    body = notification.body,
                    linkType = notification.linkType,
                    linkUrl = notification.linkUrl,
                    targetId = notification.targetId,
                    notificationId = requireNotNull(notification.id),
                    type = notification.type,
                ),
            )
        }
    }

    companion object {
        private val log = LoggerFactory.getLogger(FlowerAlertDispatchService::class.java)
        private val KST: ZoneId = ZoneId.of("Asia/Seoul")
        private const val RECENT_VISIT_DAYS = 7L
        private val RENOTIFY_AFTER: Duration = Duration.ofDays(180)
        private const val PAGE_SIZE = 500
    }
}
