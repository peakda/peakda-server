package com.peakda.server.domain.spot.application

import com.peakda.server.common.image.ImageResizer
import com.peakda.server.common.storage.ObjectStorage
import com.peakda.server.domain.spot.repository.SpotRecordPhotoRepository
import com.peakda.server.domain.spot.repository.SpotRecordPhotoUploadRepository
import org.slf4j.LoggerFactory
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.TransactionTemplate
import java.time.Instant

@Service
class SpotRecordPhotoSizeBackfillService(
    private val spotRecordPhotoRepository: SpotRecordPhotoRepository,
    private val spotRecordPhotoUploadRepository: SpotRecordPhotoUploadRepository,
    private val objectStorage: ObjectStorage,
    private val imageResizer: ImageResizer,
    transactionManager: PlatformTransactionManager,
) {
    private val log = LoggerFactory.getLogger(this::class.java)
    private val transactions = TransactionTemplate(transactionManager).apply {
        propagationBehavior = TransactionDefinition.PROPAGATION_REQUIRES_NEW
    }

    fun backfill(batchSize: Int): SpotRecordPhotoBackfillResult {
        val targets = spotRecordPhotoRepository
            .findByWidthIsNullOrderByIdAsc(PageRequest.of(0, batchSize.coerceIn(MIN_BATCH_SIZE, MAX_BATCH_SIZE)))

        var updated = 0
        targets.groupBy { it.objectKey }.forEach { (key, selected) ->
            if (fill(key)) updated += selected.size
        }

        return SpotRecordPhotoBackfillResult(
            scanned = targets.size,
            updated = updated,
            failed = targets.size - updated,
            remaining = spotRecordPhotoRepository.countByWidthIsNull(),
        )
    }

    private fun fill(key: String): Boolean =
        runCatching {
            val size = imageResizer.sizeOf(objectStorage.download(key))
            transactions.executeWithoutResult {
                // 작성 경로와 같은 순서(등록부 → 사진)로 잠가 교착을 피한다.
                spotRecordPhotoUploadRepository.updateSizeByObjectKey(key, size.width, size.height)
                spotRecordPhotoRepository.updateSizeByObjectKey(key, size.width, size.height, Instant.now())
            }
            true
        }.onFailure { e ->
            log.warn("기록 사진 크기 백필 실패 key={}", key, e)
        }.getOrDefault(false)

    companion object {
        private const val MIN_BATCH_SIZE: Int = 1
        private const val MAX_BATCH_SIZE: Int = 200
    }
}
