package com.peakda.server.common.storage

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class PrivateObjectStorageTest {

    private val base = StorageProperties(
        bucket = "media",
        endpoint = "http://localhost:19000",
        region = "ap-northeast-2",
        accessKey = "test",
        secretKey = "test",
        publicBaseUrl = "https://cdn.example.com",
    )

    @Test
    fun `비공개 버킷이 없거나 공개 버킷과 같으면 쓰지 않는다`() {
        listOf("", "media").forEach { bucket ->
            val storage = storage(base.copy(privateBucket = bucket))

            assertThat(storage.available).isFalse()
            assertThatThrownBy { storage.presignedGetUrl("key") }.isInstanceOf(IllegalStateException::class.java)
        }
    }

    @Test
    fun `비공개 버킷의 곧 만료되는 서명 주소를 준다`() {
        val url = storage(base.copy(privateBucket = "private")).presignedGetUrl("winter-coupon/a.jpg")

        assertThat(url).startsWith("http://localhost:19000/private/winter-coupon/a.jpg").contains("X-Amz-Expires=300", "X-Amz-Signature=")
    }

    private fun storage(properties: StorageProperties): PrivateObjectStorage {
        val config = StorageConfig()
        return PrivateObjectStorage(config.s3Client(properties), config.s3Presigner(properties), properties)
    }
}
