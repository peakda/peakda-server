package com.peakda.server.domain.winter.application

import com.peakda.server.domain.admin.application.AdminAuditRecorder
import com.peakda.server.domain.admin.application.RecordAdminAuditCommand
import com.peakda.server.domain.admin.entity.AdminAuditAction
import com.peakda.server.domain.admin.entity.AdminAuditTargetType
import com.peakda.server.domain.winter.entity.WinterConsentText
import com.peakda.server.domain.winter.entity.WinterPushMessage
import com.peakda.server.domain.winter.entity.WinterPushMessageKey
import com.peakda.server.domain.winter.exception.WinterTextInvalidException
import com.peakda.server.domain.winter.repository.WinterConsentTextRepository
import com.peakda.server.domain.winter.repository.WinterEventStateRepository
import com.peakda.server.domain.winter.repository.WinterPushMessageRepository
import java.time.Clock
import java.time.Instant
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** 운영자가 고치는 겨울 이벤트 문구. 푸시는 덮어쓰고, 개인정보 동의는 새 버전을 쌓는다. */
@Service
@Transactional
class WinterTextService(
    private val pushMessageRepository: WinterPushMessageRepository,
    private val consentTextRepository: WinterConsentTextRepository,
    private val stateRepository: WinterEventStateRepository,
    private val adminAuditRecorder: AdminAuditRecorder,
    private val clock: Clock = Clock.systemUTC(),
) {

    @Transactional(readOnly = true)
    fun pushMessages(): List<WinterPushMessage> = pushMessageRepository.findAll().sortedBy { it.key }

    @Transactional(readOnly = true)
    fun currentConsent(): WinterConsentText = consentTextRepository.findFirstByOrderByVersionDesc()

    @Transactional(readOnly = true)
    fun isKnownConsent(label: String): Boolean =
        WinterConsentText.versionOf(label)?.let(consentTextRepository::existsById) ?: false

    fun changePushMessage(adminId: Long, key: WinterPushMessageKey, title: String, body: String): WinterPushMessage {
        val newTitle = title.trim()
        val newBody = body.trim()
        requireFilled(newTitle, newBody)
        // 제목에는 값을 넣지 않고, 본문에도 이 상황에서 바꿔 줄 수 있는 자리만 허용한다. 아니면 중괄호가 그대로 발송된다.
        if (PLACEHOLDER.containsMatchIn(newTitle)) throw WinterTextInvalidException()
        if (PLACEHOLDER.findAll(newBody).any { it.value != key.placeholder }) throw WinterTextInvalidException()

        val message = pushMessageRepository.findById(key).orElseThrow()
        if (message.title == newTitle && message.body == newBody) return message
        message.change(newTitle, newBody, adminId)
        audit(adminId, AdminAuditAction.WINTER_PUSH_MESSAGE_UPDATE, 0, key.name)
        return pushMessageRepository.saveAndFlush(message)
    }

    fun saveConsent(adminId: Long, title: String, body: String): WinterConsentText {
        val newTitle = title.trim()
        val newBody = body.trim().replace("\r\n", "\n")
        requireFilled(newTitle, newBody)
        // 동시에 저장해도 버전이 겹치지 않게 한 줄로 세운다.
        stateRepository.findForUpdate()
        val current = currentConsent()
        if (current.title == newTitle && current.body == newBody) return current
        val saved = consentTextRepository.save(
            WinterConsentText(current.version + 1, newTitle, newBody, adminId, Instant.now(clock)),
        )
        audit(adminId, AdminAuditAction.WINTER_CONSENT_TEXT_UPDATE, saved.version.toLong(), saved.label)
        return saved
    }

    private fun requireFilled(title: String, body: String) {
        if (title.isEmpty() || body.isEmpty()) throw WinterTextInvalidException()
    }

    private fun audit(adminId: Long, action: AdminAuditAction, targetId: Long, memo: String) {
        adminAuditRecorder.record(RecordAdminAuditCommand(adminId, action, AdminAuditTargetType.WINTER_TEXT, targetId, memo))
    }

    private companion object {
        val PLACEHOLDER = Regex("""\{[^{}]*}|[{}]""")
    }
}
