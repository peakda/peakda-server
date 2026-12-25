package com.peakda.server.domain.spot.application

import com.peakda.server.domain.spot.entity.AffiliateLinkPlatform
import com.peakda.server.domain.spot.entity.ContentLinkType
import com.peakda.server.domain.spot.exception.SpotRecordInvalidAffiliateLinkException
import com.peakda.server.domain.spot.exception.SpotRecordInvalidContentLinkException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class SpotRecordLinkResolveTest {

    private val empty = SpotRecordLinks()
    private val full = SpotRecordLinks(
        contentLinkUrl = "https://blog.naver.com/louin/1",
        contentLinkType = ContentLinkType.SPONSORED,
        affiliateLinkUrl = "https://link.coupang.com/a/abc",
        affiliateProductName = "캠핑 의자",
    )

    @Test
    fun `일반 링크만 보내면 표시 없음으로 저장한다`() {
        val links = resolve(empty, SpotRecordLinkChange(contentLinkUrl = "blog.naver.com/louin/1"))

        assertThat(links).isEqualTo(SpotRecordLinks("https://blog.naver.com/louin/1", ContentLinkType.GENERAL))
    }

    @Test
    fun `일반 링크와 제휴 상품 링크를 함께 저장하고 상품명 앞뒤 공백을 지운다`() {
        val links = resolve(
            empty,
            SpotRecordLinkChange(
                contentLinkUrl = "https://youtu.be/x",
                contentLinkType = ContentLinkType.AD,
                affiliateLinkUrl = "coupa.ng/abc",
                affiliateProductName = "  캠핑 의자 ",
            ),
        )

        assertThat(links).isEqualTo(SpotRecordLinks("https://youtu.be/x", ContentLinkType.AD, "https://coupa.ng/abc", "캠핑 의자"))
    }

    @Test
    fun `링크 없이 광고·협찬 표시만 보내면 거절한다`() {
        assertThatThrownBy { resolve(empty, SpotRecordLinkChange(contentLinkType = ContentLinkType.AD)) }
            .isInstanceOf(SpotRecordInvalidContentLinkException::class.java)
        assertThatThrownBy { resolve(full, SpotRecordLinkChange(contentLinkUrl = "", contentLinkType = ContentLinkType.AD)) }
            .isInstanceOf(SpotRecordInvalidContentLinkException::class.java)
    }

    @Test
    fun `제휴 상품 링크는 상품명과 함께만 받는다`() {
        val invalid = listOf(
            SpotRecordLinkChange(affiliateLinkUrl = "https://link.coupang.com/a/abc"),
            SpotRecordLinkChange(affiliateLinkUrl = "https://link.coupang.com/a/abc", affiliateProductName = "   "),
            SpotRecordLinkChange(affiliateLinkUrl = "https://link.coupang.com/a/abc", affiliateProductName = "가".repeat(101)),
            SpotRecordLinkChange(affiliateProductName = "캠핑 의자"),
            SpotRecordLinkChange(affiliateLinkUrl = "ftp://coupang.com/a", affiliateProductName = "캠핑 의자"),
        )

        invalid.forEach { change ->
            assertThatThrownBy { resolve(empty, change) }.`as`(change.toString())
                .isInstanceOf(SpotRecordInvalidAffiliateLinkException::class.java)
        }
    }

    @Test
    fun `수정에서 보내지 않은 항목은 유지한다`() {
        assertThat(resolve(full, SpotRecordLinkChange())).isEqualTo(full)
        assertThat(resolve(full, SpotRecordLinkChange(contentLinkType = ContentLinkType.GENERAL)))
            .isEqualTo(full.copy(contentLinkType = ContentLinkType.GENERAL))
        assertThat(resolve(full, SpotRecordLinkChange(affiliateProductName = "텐트")))
            .isEqualTo(full.copy(affiliateProductName = "텐트"))
        assertThat(resolve(full, SpotRecordLinkChange(contentLinkUrl = "https://youtu.be/y")))
            .isEqualTo(full.copy(contentLinkUrl = "https://youtu.be/y"))
    }

    @Test
    fun `수정에서 빈 문자열을 보내면 링크와 딸린 값을 함께 지운다`() {
        assertThat(resolve(full, SpotRecordLinkChange(contentLinkUrl = "")))
            .isEqualTo(full.copy(contentLinkUrl = null, contentLinkType = null))
        assertThat(resolve(full, SpotRecordLinkChange(affiliateLinkUrl = "")))
            .isEqualTo(full.copy(affiliateLinkUrl = null, affiliateProductName = null))
        assertThat(resolve(full, SpotRecordLinkChange(affiliateLinkUrl = "", affiliateProductName = "")))
            .isEqualTo(full.copy(affiliateLinkUrl = null, affiliateProductName = null))
    }

    @Test
    fun `제휴 상품 링크의 판매처를 hostname 으로 분류한다`() {
        val cases = mapOf(
            "https://www.coupang.com/vp/products/1" to AffiliateLinkPlatform.COUPANG,
            "https://link.coupang.com/a/abc" to AffiliateLinkPlatform.COUPANG,
            "https://coupa.ng/abc" to AffiliateLinkPlatform.COUPANG,
            "https://smartstore.naver.com/shop/products/1" to AffiliateLinkPlatform.NAVER_SHOPPING,
            "https://m.smartstore.naver.com/shop/products/1" to AffiliateLinkPlatform.NAVER_SHOPPING,
            "https://shopping.naver.com/window-products/1" to AffiliateLinkPlatform.NAVER_SHOPPING,
            "https://brand.naver.com/brand/products/1" to AffiliateLinkPlatform.NAVER_SHOPPING,
            "https://naver.com/shop" to AffiliateLinkPlatform.UNSUPPORTED,
            "https://coupang.com.evil.example/a" to AffiliateLinkPlatform.UNSUPPORTED,
            "https://www.11st.co.kr/products/1" to AffiliateLinkPlatform.UNSUPPORTED,
        )

        cases.forEach { (url, platform) ->
            assertThat(SpotRecordContentLinkPolicy.classifyAffiliate(url)).`as`(url).isEqualTo(platform)
        }
    }

    private fun resolve(current: SpotRecordLinks, change: SpotRecordLinkChange) =
        SpotRecordContentLinkPolicy.resolve(current, change)
}
