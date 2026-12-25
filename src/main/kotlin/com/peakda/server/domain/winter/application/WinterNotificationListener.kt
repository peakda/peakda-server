package com.peakda.server.domain.winter.application

import com.peakda.server.domain.notification.application.NotificationPublisher
import com.peakda.server.domain.user.repository.UserRepository
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionPhase
import org.springframework.transaction.event.TransactionalEventListener

@Component
class WinterNotificationListener(
    private val userRepository: UserRepository,
    private val notificationPublisher: NotificationPublisher,
    private val notifications: WinterNotifications,
) {

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onTogetherCompleted(event: WinterTogetherCompletedEvent) {
        val friend = userRepository.findById(event.inviteeId).orElse(null) ?: return
        notificationPublisher.publish(notifications.togetherCompleted(event.inviterId, friend.nickname))
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onBingoProgressed(event: WinterBingoProgressedEvent) {
        if (event.firstLine) notificationPublisher.publish(notifications.firstLine(event.userId))
        if (event.allClear) notificationPublisher.publish(notifications.allClear(event.userId))
    }
}
