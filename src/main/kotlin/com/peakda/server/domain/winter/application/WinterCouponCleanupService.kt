package com.peakda.server.domain.winter.application

import com.peakda.server.common.storage.PrivateObjectStorage
import com.peakda.server.common.storage.StorageException
import com.peakda.server.domain.winter.entity.WinterCaptureDeletion
import com.peakda.server.domain.winter.repository.WinterCaptureDeletionRepository
import com.peakda.server.domain.winter.repository.WinterCouponEntryRepository
import com.peakda.server.domain.winter.repository.WinterEventStateRepository
import java.time.Clock
import java.time.Instant
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

/** 발표 후 보관 기간이 지난 응모의 개인정보와, 쓰지 않는 캡처를 지운다. */
@Service
class WinterCouponCleanupService(
    private val entryRepository: WinterCouponEntryRepository,
    private val stateRepository: WinterEventStateRepository,
    private val captureDeletionRepository: WinterCaptureDeletionRepository,
    private val privateStorage: PrivateObjectStorage,
    private val properties: WinterEventProperties,
    transactionManager: PlatformTransactionManager,
    private val clock: Clock = Clock.systemUTC(),
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val transaction = TransactionTemplate(transactionManager)

    fun hasWork(): Boolean {
        val now = clock.instant()
        return captureDeletionRepository.existsByDeleteAfterLessThanEqual(now) || hasExpiredEntry(now)
    }

    /** @return 지운 응모 정보와 캡처 파일 수 */
    fun cleanUp(): Int {
        val now = clock.instant()
        var purged = 0
        while (hasExpiredEntry(now)) purged += transaction.execute { purgeBatch(now) } ?: 0
        return purged + deleteCaptures(now)
    }

    private fun hasExpiredEntry(now: Instant): Boolean {
        val announcedAt = stateRepository.find().announcedAt ?: return false
        return !now.isBefore(announcedAt.plus(properties.couponRetention)) && entryRepository.existsByPurgedAtIsNull()
    }

    private fun purgeBatch(now: Instant): Int {
        val entries = entryRepository.findTop500ByPurgedAtIsNullOrderById()
        captureDeletionRepository.saveAll(entries.mapNotNull { it.captureKey }.map { WinterCaptureDeletion(it, now) })
        entries.forEach { it.purge(now) }
        return entries.size
    }

    private fun deleteCaptures(now: Instant): Int {
        if (!privateStorage.available) return 0
        return captureDeletionRepository.findTop100ByDeleteAfterLessThanEqualOrderByDeleteAfter(now).count { deletion ->
            try {
                privateStorage.delete(deletion.objectKey)
                captureDeletionRepository.deleteById(deletion.objectKey)
                true
            } catch (e: StorageException) {
                log.warn("겨울 응모 캡처 삭제 실패. 다음 실행에서 다시 시도한다. key={}", deletion.objectKey)
                false
            }
        }
    }
}
