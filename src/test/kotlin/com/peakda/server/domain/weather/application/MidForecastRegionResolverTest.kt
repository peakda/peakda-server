package com.peakda.server.domain.weather.application

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class MidForecastRegionResolverTest {
    @Test
    fun `시도 코드로 중기예보 구역을 정한다`() {
        assertThat(MidForecastRegionResolver.resolve("11", "11710")).isEqualTo("SEOUL")
        assertThat(MidForecastRegionResolver.resolve("48", "48129")).isEqualTo("GYEONGNAM")
        assertThat(MidForecastRegionResolver.resolve("50", "50110")).isEqualTo("JEJU")
    }

    @Test
    fun `강원은 영동 시군구만 영동 구역이고 나머지는 영서 구역이다`() {
        assertThat(MidForecastRegionResolver.resolve("51", "51150")).isEqualTo("GANGWON_YEONGDONG")
        assertThat(MidForecastRegionResolver.resolve("51", "51110")).isEqualTo("GANGWON_YEONGSEO")
    }

    @Test
    fun `전남광주통합특별시는 옛 광주 자치구만 광주 구역이고 나머지는 전남 구역이다`() {
        assertThat(MidForecastRegionResolver.resolve("12", "12210")).isEqualTo("GWANGJU")
        assertThat(MidForecastRegionResolver.resolve("12", "12870")).isEqualTo("JEONNAM")
    }

    @Test
    fun `법정동 코드가 없으면 구역을 정하지 않는다`() {
        assertThat(MidForecastRegionResolver.resolve(null, null)).isNull()
        assertThat(MidForecastRegionResolver.resolve("99", "99110")).isNull()
    }

    @Test
    fun `주소의 시도 이름으로 중기예보 구역을 정하고 강원은 시군까지 본다`() {
        assertThat(MidForecastRegionResolver.resolveByAddress("제주 서귀포시")).isEqualTo("JEJU")
        assertThat(MidForecastRegionResolver.resolveByAddress("제주특별자치도 서귀포시 성산읍 일출로 284-12")).isEqualTo("JEJU")
        assertThat(MidForecastRegionResolver.resolveByAddress("경상북도 포항시 남구")).isEqualTo("GYEONGBUK")
        assertThat(MidForecastRegionResolver.resolveByAddress("경기 광주시 남한산성면")).isEqualTo("GYEONGGI")
        assertThat(MidForecastRegionResolver.resolveByAddress("강원특별자치도 강릉시 강동면")).isEqualTo("GANGWON_YEONGDONG")
        assertThat(MidForecastRegionResolver.resolveByAddress("강원 춘천시")).isEqualTo("GANGWON_YEONGSEO")
        assertThat(MidForecastRegionResolver.resolveByAddress("전남광주통합특별시 북구")).isEqualTo("GWANGJU")
        assertThat(MidForecastRegionResolver.resolveByAddress("전남광주통합특별시 여수시")).isEqualTo("JEONNAM")
    }

    @Test
    fun `주소에서 시도나 강원 시군을 알 수 없으면 구역을 정하지 않는다`() {
        assertThat(MidForecastRegionResolver.resolveByAddress("강원")).isNull()
        assertThat(MidForecastRegionResolver.resolveByAddress("성산읍 일출로 284-12")).isNull()
        listOf("광주시 남한산성면", "세종대로 110", "서울숲길 1", "강원 영동", "충청").forEach {
            assertThat(MidForecastRegionResolver.resolveByAddress(it)).describedAs(it).isNull()
        }
        assertThat(MidForecastRegionResolver.resolveByAddress(" ")).isNull()
        assertThat(MidForecastRegionResolver.resolveByAddress(null)).isNull()
    }
}
