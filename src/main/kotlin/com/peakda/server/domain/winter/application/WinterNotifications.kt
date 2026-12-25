package com.peakda.server.domain.winter.application

import com.peakda.server.domain.notification.application.CreateNotificationCommand
import com.peakda.server.domain.notification.entity.NotificationType
import com.peakda.server.domain.winter.entity.WinterPushMessageKey
import com.peakda.server.domain.winter.repository.WinterPushMessageRepository
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import org.springframework.stereotype.Component

@Component
class WinterNotifications(
    private val pushMessageRepository: WinterPushMessageRepository,
) {

    fun togetherCompleted(inviterId: Long, friendNickname: String): CreateNotificationCommand =
        compose(WinterPushMessageKey.TOGETHER_COMPLETED, listOf(inviterId), friendNickname).single()

    fun firstLine(userId: Long): CreateNotificationCommand = compose(WinterPushMessageKey.FIRST_LINE, listOf(userId)).single()

    fun allClear(userId: Long): CreateNotificationCommand = compose(WinterPushMessageKey.ALL_CLEAR, listOf(userId)).single()

    fun deadline(userIds: List<Long>, allClearIds: Set<Long>, endsAt: Instant): List<CreateNotificationCommand> {
        val lastDay = DEADLINE_FORMAT.format(endsAt.minusNanos(1))
        val (allClear, inProgress) = userIds.partition { it in allClearIds }
        return compose(WinterPushMessageKey.DEADLINE_COUPON, allClear, lastDay) +
            compose(WinterPushMessageKey.DEADLINE_BINGO, inProgress, lastDay)
    }

    fun couponAnnounced(userIds: List<Long>): List<CreateNotificationCommand> =
        compose(WinterPushMessageKey.COUPON_ANNOUNCED, userIds)

    private fun compose(key: WinterPushMessageKey, userIds: List<Long>, value: String = ""): List<CreateNotificationCommand> {
        if (userIds.isEmpty()) return emptyList()
        val message = pushMessageRepository.findById(key).orElseThrow()
        val body = key.placeholder?.let { message.body.replace(it, value) } ?: message.body
        return userIds.map { userId ->
            CreateNotificationCommand(
                recipientId = userId,
                type = NotificationType.WINTER,
                title = message.title,
                body = body,
                linkUrl = key.linkPath,
            )
        }
    }

    private companion object {
        val DEADLINE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("M월 d일").withZone(ZoneId.of("Asia/Seoul"))
    }
}
