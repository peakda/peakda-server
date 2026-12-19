package com.peakda.server.domain.spot.application

import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.storage.ObjectStorage
import com.peakda.server.common.storage.StorageException
import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.spot.entity.SpotRecord
import com.peakda.server.domain.spot.entity.SpotRecordPhoto
import com.peakda.server.domain.spot.entity.SpotRecordPhotoUpload
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.repository.SpotRecordPhotoRepository
import com.peakda.server.domain.spot.repository.SpotRecordPhotoUploadRepository
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.bean.override.mockito.MockitoBean
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

class SpotRecordPhotoSizeIntegrationTest : IntegrationTestSupport() {
    @Autowired lateinit var backfill: SpotRecordPhotoSizeBackfillService
    @Autowired lateinit var recordService: SpotRecordService
    @Autowired lateinit var photos: SpotRecordPhotoRepository
    @Autowired lateinit var uploads: SpotRecordPhotoUploadRepository
    @Autowired lateinit var records: SpotRecordRepository

    @MockitoBean lateinit var storage: ObjectStorage
    @MockitoBean lateinit var assembler: SpotRecordResponseAssembler

    @BeforeEach
    @AfterEach
    fun clean() {
        photos.deleteAllInBatch()
        uploads.deleteAllInBatch()
        records.deleteAllInBatch()
    }

    @Test
    fun `백필은 main 이미지 크기를 같은 key의 모든 사진과 업로드 등록부에 채운다`() {
        val key = key(7L, "shared")
        val first = saveRecord(7L)
        val second = saveRecord(7L)
        photos.saveAndFlush(SpotRecordPhoto(first, key, 1))
        photos.saveAndFlush(SpotRecordPhoto(second, key, 1))
        uploads.saveAndFlush(upload(key, 7L))
        `when`(storage.download(key)).thenReturn(jpeg(900, 1600))

        val result = backfill.backfill(50)

        assertThat(result.scanned).isEqualTo(2)
        assertThat(result.updated).isEqualTo(2)
        assertThat(result.failed).isZero()
        assertThat(result.remaining).isZero()
        assertThat(photos.findAll().map { it.width to it.height }).containsOnly(900 to 1600)
        val upload = uploads.findById(key).orElseThrow()
        assertThat(upload.width to upload.height).isEqualTo(900 to 1600)
    }

    @Test
    fun `원본을 내려받지 못한 사진은 실패로 세고 다음 실행에 남긴다`() {
        val broken = key(7L, "broken")
        val ok = key(7L, "ok")
        val recordId = saveRecord(7L)
        photos.saveAndFlush(SpotRecordPhoto(recordId, broken, 1))
        photos.saveAndFlush(SpotRecordPhoto(recordId, ok, 2))
        `when`(storage.download(broken)).thenThrow(StorageException(ErrorCode.STORAGE_DOWNLOAD_FAILED))
        `when`(storage.download(ok)).thenReturn(jpeg(1600, 1200))

        val result = backfill.backfill(50)

        assertThat(result.updated).isEqualTo(1)
        assertThat(result.failed).isEqualTo(1)
        assertThat(result.remaining).isEqualTo(1)
        val byKey = photos.findBySpotRecordIdOrderBySortOrderAsc(recordId).associateBy { it.objectKey }
        assertThat(byKey.getValue(broken).width).isNull()
        assertThat(byKey.getValue(ok).width to byKey.getValue(ok).height).isEqualTo(1600 to 1200)
    }

    @Test
    fun `기록에 사진을 붙이면 업로드 때 저장한 크기를 사진에 옮긴다`() {
        val key = key(7L, "attach")
        val recordId = saveRecord(7L)
        uploads.saveAndFlush(upload(key, 7L, width = 1200, height = 1600))

        recordService.update(UpdateSpotRecordCommand(recordId, 7L, null, null, null, null, null, listOf(key)))

        val photo = photos.findBySpotRecordIdOrderBySortOrderAsc(recordId).single()
        assertThat(photo.width to photo.height).isEqualTo(1200 to 1600)
    }

    @Test
    fun `사진 순서만 바꿔도 이미 채운 크기를 유지한다`() {
        val legacy = key(7L, "legacy")
        val recordId = saveRecord(7L)
        photos.saveAndFlush(SpotRecordPhoto(recordId, legacy, 1, width = 640, height = 480))

        recordService.update(UpdateSpotRecordCommand(recordId, 7L, null, null, null, null, null, listOf(legacy)))

        val photo = photos.findBySpotRecordIdOrderBySortOrderAsc(recordId).single()
        assertThat(photo.width to photo.height).isEqualTo(640 to 480)
    }

    private fun saveRecord(userId: Long): Long = requireNotNull(
        records.saveAndFlush(SpotRecord(spotId = 901L, userId = userId, status = SpotRecordStatus.PUBLISHED)).id,
    )

    private fun upload(key: String, ownerId: Long, width: Int? = null, height: Int? = null) = SpotRecordPhotoUpload(
        objectKey = key,
        ownerId = ownerId,
        variantNames = SpotRecordPhotoPolicy.CURRENT_VARIANT_NAMES,
        evidence = "SERVER_UPLOAD",
        width = width,
        height = height,
    )

    private fun key(ownerId: Long, suffix: String) =
        "spot-records/$ownerId/2026/12/123e4567-e89b-42d3-a456-" +
            suffix.hashCode().toUInt().toString().padStart(12, '0').takeLast(12) + "/main.jpg"

    private fun jpeg(width: Int, height: Int): ByteArray {
        val output = ByteArrayOutputStream()
        ImageIO.write(BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "jpg", output)
        return output.toByteArray()
    }
}
