package com.peakda.server.domain.notification.application

import com.peakda.server.domain.feed.application.ReactionAddedEvent
import com.peakda.server.domain.notification.entity.NotificationLinkType
import com.peakda.server.domain.notification.entity.NotificationType
import com.peakda.server.domain.user.application.FollowCreatedEvent
import com.peakda.server.domain.user.repository.UserRepository
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionPhase
import org.springframework.transaction.event.TransactionalEventListener

/**
 * 소셜 활동(팔로우·리액션) 이벤트를 원본 트랜잭션 커밋 후 수신해 알림을 생성한다.
 */
@Component
class NotificationEventListener(
    private val userRepository: UserRepository,
    private val notificationPublisher: NotificationPublisher,
) {

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onFollowCreated(event: FollowCreatedEvent) {
        val actor = userRepository.findById(event.followerId).orElse(null) ?: return
        notificationPublisher.publish(
            CreateNotificationCommand(
                recipientId = event.followingId,
                actorUserId = event.followerId,
                type = NotificationType.FOLLOW,
                title = "새 팔로워",
                body = "${actor.nickname}님이 회원님을 팔로우했습니다.",
                linkType = NotificationLinkType.INTERNAL,
                targetId = event.followerId,
            ),
        )
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onReactionAdded(event: ReactionAddedEvent) {
        if (event.actorId == event.recordOwnerId) return
        val actor = userRepository.findById(event.actorId).orElse(null) ?: return
        notificationPublisher.publish(
            CreateNotificationCommand(
                recipientId = event.recordOwnerId,
                actorUserId = event.actorId,
                type = NotificationType.REACTION,
                title = "새 반응",
                body = "${actor.nickname}님이 회원님의 기록에 반응했습니다.",
                linkType = NotificationLinkType.INTERNAL,
                targetId = event.recordId,
            ),
        )
    }
}
