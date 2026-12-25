package com.peakda.server.domain.notification.application

import com.peakda.server.domain.notification.entity.Notification
import com.peakda.server.domain.notification.repository.DeviceTokenRepository
import com.peakda.server.infrastructure.push.PushPayload
import com.peakda.server.infrastructure.push.PushSender
import org.springframework.stereotype.Component

/**
 * 알림을 저장하고 푸시를 보낸다. 트랜잭션 밖에서 부른다.
 * 알림 저장은 [NotificationService] 자체 트랜잭션으로 먼저 커밋되고, 푸시 발송은 그 뒤 트랜잭션 밖에서 실행된다 —
 * 커밋되지 않은 알림이 발송되지 않고, 푸시 실패가 알림 저장을 롤백하지 않으며, 외부 호출 동안 DB 커넥션을 점유하지 않는다.
 */
@Component
class NotificationPublisher(
    private val notificationService: NotificationService,
    private val deviceTokenRepository: DeviceTokenRepository,
    private val pushSender: PushSender,
) {

    fun publish(command: CreateNotificationCommand) {
        val notification = notificationService.create(command)
        val tokens = deviceTokenRepository.findByUserId(command.recipientId)
        if (tokens.isEmpty()) return
        pushSender.send(tokens, payloadOf(notification))
    }

    /** 이미 저장한 알림의 푸시만 보낸다. 받는 사람마다 알림은 하나여야 한다. */
    fun push(notifications: List<Notification>) {
        if (notifications.isEmpty()) return
        val byRecipient = notifications.associateBy { it.recipientId }
        deviceTokenRepository.findByUserIdIn(byRecipient.keys).groupBy { it.userId }.forEach { (userId, tokens) ->
            pushSender.send(tokens, payloadOf(byRecipient.getValue(userId)))
        }
    }

    private fun payloadOf(notification: Notification) = PushPayload(
        title = notification.title,
        body = notification.body,
        linkType = notification.linkType,
        linkUrl = notification.linkUrl,
        targetId = notification.targetId,
        notificationId = requireNotNull(notification.id),
        type = notification.type,
    )
}
