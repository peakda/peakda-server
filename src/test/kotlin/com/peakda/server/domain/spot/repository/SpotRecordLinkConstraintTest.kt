package com.peakda.server.domain.spot.repository

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.spot.entity.AffiliateLinkPlatform
import com.peakda.server.domain.spot.entity.ContentLinkPlatform
import com.peakda.server.domain.spot.entity.ContentLinkType
import com.peakda.server.domain.spot.entity.SpotRecord
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException

class SpotRecordLinkConstraintTest : IntegrationTestSupport() {

    @Autowired
    lateinit var records: SpotRecordRepository

    @AfterEach
    fun clean() {
        records.deleteAllInBatch()
    }

    @Test
    fun `일반 링크와 표시, 제휴 링크와 판매처·상품명이 함께 있을 때만 저장된다`() {
        val saved = records.saveAndFlush(
            record().apply {
                contentLinkUrl = "https://youtu.be/x"
                contentLinkPlatform = ContentLinkPlatform.YOUTUBE
                contentLinkType = ContentLinkType.SPONSORED
                affiliateLinkUrl = "https://coupa.ng/abc"
                affiliateLinkPlatform = AffiliateLinkPlatform.COUPANG
                affiliateProductName = "캠핑 의자"
            },
        )
        assertThat(records.findById(requireNotNull(saved.id)).orElseThrow().affiliateProductName).isEqualTo("캠핑 의자")

        assertThatThrownBy {
            records.saveAndFlush(
                record().apply {
                    contentLinkUrl = "https://youtu.be/x"
                    contentLinkPlatform = ContentLinkPlatform.YOUTUBE
                },
            )
        }.isInstanceOf(DataIntegrityViolationException::class.java)

        assertThatThrownBy {
            records.saveAndFlush(
                record().apply {
                    affiliateLinkUrl = "https://coupa.ng/abc"
                    affiliateLinkPlatform = AffiliateLinkPlatform.COUPANG
                },
            )
        }.isInstanceOf(DataIntegrityViolationException::class.java)
    }

    private fun record() = SpotRecord(spotId = 901L, userId = 7L, status = SpotRecordStatus.DRAFT)
}
