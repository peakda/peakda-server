package com.peakda.server.domain.winter.application

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.image.ImageException
import com.peakda.server.common.image.ImageFormat
import com.peakda.server.common.image.ImageResizer
import com.peakda.server.common.image.ImageVariant
import com.peakda.server.common.image.ResizeMode
import com.peakda.server.common.storage.PrivateObjectStorage
import com.peakda.server.domain.winter.entity.WinterCaptureDeletion
import com.peakda.server.domain.winter.entity.WinterCouponEntry
import com.peakda.server.domain.winter.entity.WinterMission
import com.peakda.server.domain.winter.entity.WinterNextEventConsent
import com.peakda.server.domain.winter.exception.WinterCouponBingoIncompleteException
import com.peakda.server.domain.winter.exception.WinterCouponEntryInvalidException
import com.peakda.server.domain.winter.exception.WinterCouponEntryNotFoundException
import com.peakda.server.domain.winter.exception.WinterCouponNotEditableException
import com.peakda.server.domain.winter.exception.WinterCouponUnavailableException
import com.peakda.server.domain.winter.exception.WinterEventEndedException
import com.peakda.server.domain.winter.repository.WinterBingoCompletionRepository
import com.peakda.server.domain.winter.repository.WinterCaptureDeletionRepository
import com.peakda.server.domain.winter.repository.WinterCouponEntryRepository
import com.peakda.server.domain.winter.repository.WinterEventStateRepository
import com.peakda.server.domain.winter.repository.WinterNextEventConsentRepository
import java.time.Clock
import java.time.Duration
import java.time.temporal.ChronoUnit
import java.util.UUID
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.web.multipart.MultipartFile

@Service
class WinterCouponService(
    private val entryRepository: WinterCouponEntryRepository,
    private val stateRepository: WinterEventStateRepository,
    private val completionRepository: WinterBingoCompletionRepository,
    private val captureDeletionRepository: WinterCaptureDeletionRepository,
    private val consentRepository: WinterNextEventConsentRepository,
    private val textService: WinterTextService,
    private val privateStorage: PrivateObjectStorage,
    private val imageResizer: ImageResizer,
    private val properties: WinterEventProperties,
    transactionManager: PlatformTransactionManager,
    private val clock: Clock = Clock.systemUTC(),
) {
    private val transaction = TransactionTemplate(transactionManager)

    @Transactional(readOnly = true)
    fun get(userId: Long): WinterCouponEntryView? =
        entryRepository.findByUserId(userId)?.let { toView(it, stateRepository.find().announced) }

    /** 이미지 변환과 업로드를 기다리는 동안 DB 커넥션을 쥐지 않도록 앞뒤로 트랜잭션을 나눈다. */
    fun submit(command: SubmitWinterCouponCommand): WinterCouponEntryView {
        if (properties.isEnded(clock.instant())) throw WinterEventEndedException()
        val instagramId = command.instagramId.trim().removePrefix("@")
        val consentVersion = command.consentVersion.trim()
        if (!INSTAGRAM_ID.matches(instagramId) || !textService.isKnownConsent(consentVersion)) {
            throw WinterCouponEntryInvalidException()
        }
        val phone = command.phone?.takeIf { it.isNotBlank() }?.let(::normalizePhone)
        val capture = command.capture?.takeUnless { it.isEmpty }
        val isFirst = entryRepository.findByUserId(command.userId) == null
        if (isFirst && (phone == null || capture == null)) throw WinterCouponEntryInvalidException()
        if (completionRepository.countByUserId(command.userId) < WinterMission.entries.size) {
            throw WinterCouponBingoIncompleteException()
        }

        val captureKey = capture?.let(::uploadCapture)
        return requireNotNull(
            transaction.execute { save(command.userId, instagramId, phone, captureKey, consentVersion) },
        )
    }

    /** 당첨자는 쿠폰을 보내기 전까지 받을 번호를 바꿀 수 있다. */
    @Transactional
    fun changePhone(userId: Long, phone: String): WinterCouponEntryView {
        val normalized = normalizePhone(phone)
        val announced = stateRepository.findForUpdate().announced
        val entry = entryRepository.findByUserId(userId) ?: throw WinterCouponEntryNotFoundException()
        if (!isPhoneEditable(entry, announced)) throw WinterCouponNotEditableException()
        entry.changePhone(normalized)
        return toView(entry, announced)
    }

    @Transactional
    fun changeNextEventConsent(userId: Long, agreed: Boolean, consentVersion: String): Boolean =
        consentRepository.save(WinterNextEventConsent(userId, agreed, consentVersion.trim(), clock.instant())).agreed

    private fun save(
        userId: Long,
        instagramId: String,
        phone: String?,
        captureKey: String?,
        consentVersion: String,
    ): WinterCouponEntryView {
        val announced = stateRepository.findForUpdate().announced
        // DB 가 마이크로초까지만 저장한다. 관리자가 돌려보낸 값과 그대로 비교할 수 있게 맞춘다.
        val now = clock.instant().truncatedTo(ChronoUnit.MICROS)
        if (announced || properties.isEnded(now)) throw WinterEventEndedException()

        val existing = entryRepository.findByUserId(userId)
        val previousCaptureKey = existing?.captureKey
        val entry = if (existing == null) {
            entryRepository.save(
                WinterCouponEntry(
                    userId = userId,
                    instagramId = instagramId,
                    phone = phone ?: throw WinterCouponEntryInvalidException(),
                    captureKey = captureKey ?: throw WinterCouponEntryInvalidException(),
                    consentVersion = consentVersion,
                    submittedAt = now,
                ),
            )
        } else {
            existing.apply { resubmit(instagramId, phone, captureKey, consentVersion, now) }
        }
        if (captureKey != null) {
            captureDeletionRepository.deleteById(captureKey)
            if (previousCaptureKey != null) captureDeletionRepository.save(WinterCaptureDeletion(previousCaptureKey, now))
        }
        return toView(entry, announced)
    }

    private fun uploadCapture(capture: MultipartFile): String {
        if (!privateStorage.available) throw WinterCouponUnavailableException()
        if (capture.size > CAPTURE_MAX_BYTES) throw ImageException(ErrorCode.IMAGE_SIZE_EXCEEDED)
        // 다시 인코딩해 촬영 위치 같은 메타데이터를 남기지 않는다.
        val image = imageResizer.resize(capture.bytes, listOf(CAPTURE_VARIANT)).single()
        val key = "winter-coupon/${UUID.randomUUID()}.${CAPTURE_VARIANT.format.extension}"
        captureDeletionRepository.save(WinterCaptureDeletion(key, clock.instant().plus(UPLOAD_GRACE)))
        privateStorage.upload(key, image.bytes, CAPTURE_VARIANT.format.mimeType)
        return key
    }

    private fun toView(entry: WinterCouponEntry, announced: Boolean) = WinterCouponEntryView(
        instagramId = entry.instagramId,
        maskedPhone = entry.maskedPhone,
        status = WinterCouponStatus.of(entry, announced),
        submittedAt = entry.submittedAt,
        consentVersion = entry.consentVersion,
        entryEditable = isEntryEditable(announced),
        phoneEditable = isPhoneEditable(entry, announced),
    )

    private fun isEntryEditable(announced: Boolean) = !announced && !properties.isEnded(clock.instant())

    private fun isPhoneEditable(entry: WinterCouponEntry, announced: Boolean) = isEntryEditable(announced) ||
        (announced && entry.winner && entry.couponSentAt == null && entry.purgedAt == null)

    private fun normalizePhone(phone: String): String =
        phone.trim().takeIf(PHONE::matches)?.replace("-", "") ?: throw WinterCouponEntryInvalidException()

    private companion object {
        val INSTAGRAM_ID = Regex("[A-Za-z0-9._]{1,30}")
        val PHONE = Regex("010-?[0-9]{4}-?[0-9]{4}")
        const val CAPTURE_MAX_BYTES = 10L * 1024 * 1024
        val CAPTURE_VARIANT = ImageVariant("capture", 2160, 3840, ResizeMode.FIT, ImageFormat.JPEG, upscale = false)
        val UPLOAD_GRACE: Duration = Duration.ofHours(1)
    }
}
