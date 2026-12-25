package com.peakda.server.domain.winter.application

import com.peakda.server.common.exception.BusinessException
import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.winter.entity.WinterPushMessageKey
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Transactional

@Transactional
class WinterTextServiceTest : IntegrationTestSupport() {

    @Autowired lateinit var service: WinterTextService
    @Autowired lateinit var notifications: WinterNotifications

    @Test
    fun `모든 상황의 문구가 준비돼 있고 저장된 문구에는 쓸 수 있는 자리만 있다`() {
        val messages = service.pushMessages()

        assertThat(messages.map { it.key }).containsExactlyElementsOf(WinterPushMessageKey.entries)
        messages.forEach { service.changePushMessage(ADMIN_ID, it.key, it.title, it.body) }
    }

    @Test
    fun `고친 문구로 보내고 자리를 값으로 바꾼다`() {
        service.changePushMessage(ADMIN_ID, WinterPushMessageKey.TOGETHER_COMPLETED, " 짝꿍 완성 ", "{친구}님, {친구}님과 채웠어요")

        val command = notifications.togetherCompleted(7, "예림")

        assertThat(listOf(command.recipientId, command.title, command.body, command.linkUrl))
            .containsExactly(7L, "짝꿍 완성", "예림님, 예림님과 채웠어요", "/winter/bingo")
    }

    @Test
    fun `비어 있거나 바꿔 줄 수 없는 중괄호가 있으면 거절한다`() {
        val key = WinterPushMessageKey.FIRST_LINE
        listOf(" " to "본문", "제목" to " ", "제목" to "{친구}님", "제목" to "닫지 않은 {마감일", "{마감일}" to "본문").forEach { (title, body) ->
            assertThatThrownBy { service.changePushMessage(ADMIN_ID, key, title, body) }
                .isInstanceOfSatisfying(BusinessException::class.java) { assertThat(it.errorCode).isEqualTo(ErrorCode.WINTER_TEXT_INVALID) }
        }
    }

    companion object {
        private const val ADMIN_ID = 1L
    }
}
