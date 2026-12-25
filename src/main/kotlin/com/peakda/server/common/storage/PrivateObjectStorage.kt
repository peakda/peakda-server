package com.peakda.server.common.storage

import org.springframework.stereotype.Component
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.presigner.S3Presigner

/** 공개 주소로 열리면 안 되는 파일의 저장소. 조회는 곧 만료되는 주소로만 한다. */
@Component
class PrivateObjectStorage(
    s3Client: S3Client,
    s3Presigner: S3Presigner,
    properties: StorageProperties,
) {
    private val storage = S3ObjectStorage(
        s3Client,
        s3Presigner,
        properties.copy(bucket = properties.privateBucket, presignedUrlTtlSeconds = properties.privateUrlTtlSeconds),
    )

    val available: Boolean = properties.privateBucket.isNotBlank() && properties.privateBucket != properties.bucket

    fun upload(key: String, bytes: ByteArray, contentType: String) {
        checkAvailable()
        storage.upload(key, bytes, contentType)
    }

    fun delete(key: String) {
        checkAvailable()
        storage.delete(key)
    }

    fun presignedGetUrl(key: String): String {
        checkAvailable()
        return storage.presignedGetUrl(key)
    }

    private fun checkAvailable() = check(available) { "비공개 버킷이 설정되지 않았다" }
}
