package com.peakda.server.domain.winter.application

import com.peakda.server.domain.notification.application.CreateNotificationCommand
import com.peakda.server.domain.notification.entity.NotificationType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object WinterNotifications {
    private const val BINGO_PATH = "/winter/bingo"
    private const val COUPON_PATH = "/winter/coupon"
    private const val COUPON_RESULT_PATH = "/winter/coupon/result"
    private val DEADLINE_FORMAT = DateTimeFormatter.ofPattern("M월 d일").withZone(ZoneId.of("Asia/Seoul"))

    fun togetherCompleted(inviterId: Long, friendNickname: String) =
        command(inviterId, "함께 칸을 채웠어요", "${friendNickname}님과 함께 겨울 빙고 칸을 채웠어요.", BINGO_PATH)

    fun firstLine(userId: Long) =
        command(userId, "겨울 빙고 첫 줄 완성", "한 줄을 채웠어요. 남은 칸도 채워 보세요.", BINGO_PATH)

    fun allClear(userId: Long) =
        command(userId, "겨울 빙고 올클리어", "9칸을 모두 채웠어요. 커피 쿠폰에 응모해 보세요.", BINGO_PATH)

    fun deadline(userId: Long, isAllClear: Boolean, endsAt: Instant): CreateNotificationCommand {
        val lastDay = DEADLINE_FORMAT.format(endsAt.minusNanos(1))
        return if (isAllClear) {
            command(userId, "커피 쿠폰 응모가 곧 끝나요", "${lastDay}까지 응모할 수 있어요.", COUPON_PATH)
        } else {
            command(userId, "겨울 빙고가 곧 끝나요", "${lastDay}까지 남은 칸을 채울 수 있어요.", BINGO_PATH)
        }
    }

    fun couponAnnounced(userId: Long) =
        command(userId, "커피 쿠폰 당첨자를 발표했어요", "응모 결과를 확인해 보세요.", COUPON_RESULT_PATH)

    private fun command(userId: Long, title: String, body: String, path: String) = CreateNotificationCommand(
        recipientId = userId,
        type = NotificationType.WINTER,
        title = title,
        body = body,
        linkUrl = path,
    )
}
