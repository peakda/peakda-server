package com.peakda.server.common.address

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ProvinceTest {

    @Test
    fun `주소 첫 토큰을 정식 이름과 약칭 모두로 시도로 읽는다`() {
        assertThat(Province.ofAddress("강원특별자치도 속초시 설악산로 1")).isEqualTo(Province.GANGWON)
        assertThat(Province.ofAddress("강원도 속초시")).isEqualTo(Province.GANGWON)
        assertThat(Province.ofAddress("전남 순천시 순천만길")).isEqualTo(Province.JEONNAM)
        assertThat(Province.ofAddress("전북특별자치도 전주시")).isEqualTo(Province.JEONBUK)
        assertThat(Province.ofAddress("  서울특별시   종로구 ")).isEqualTo(Province.SEOUL)
        assertThat(Province.ofAddress("경기 광주시 퇴촌면")).isEqualTo(Province.GYEONGGI)
        assertThat(Province.ofAddress("광주광역시 북구")).isEqualTo(Province.GWANGJU)
    }

    @Test
    fun `시도를 알 수 없으면 null 이다`() {
        assertThat(Province.ofAddress(null)).isNull()
        assertThat(Province.ofAddress("")).isNull()
        assertThat(Province.ofAddress("속초시 설악산로")).isNull()
    }

    @Test
    fun `짧은 지역 표기는 시도 약칭과 시군구다`() {
        assertThat(Province.shortRegion("강원특별자치도 속초시 설악산로 1")).isEqualTo("강원 속초시")
        assertThat(Province.shortRegion("전라남도 순천시 순천만길 513")).isEqualTo("전남 순천시")
        assertThat(Province.shortRegion("서울특별시 종로구 사직로 161")).isEqualTo("서울 종로구")
        assertThat(Province.shortRegion("경기도 가평군 상면")).isEqualTo("경기 가평군")
        assertThat(Province.shortRegion("세종특별자치시 한누리대로 2130")).isEqualTo("세종")
        assertThat(Province.shortRegion("어딘가 속초시")).isNull()
    }
}
