package com.peakda.server.domain.festival.application

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class FestivalSeriesKeyTest {

    @Test
    fun `회차, 연도, 기호, 공백을 뺀 이름과 시도로 키를 만든다`() {
        val keys = listOf(
            FestivalSeriesKey.of("제62회 진해군항제", "경상남도 창원시 진해구", null),
            FestivalSeriesKey.of("2026 진해 군항제", "경남 창원시", null),
            FestivalSeriesKey.of("진해군항제(2025년)", null, "경상남도 창원시 진해구 중원로"),
            FestivalSeriesKey.of("제 3 회 진해군항제", "경상남도 창원시", null),
        )

        assertThat(keys.toSet()).containsExactly("GYEONGNAM:진해군항제")
    }

    @Test
    fun `시도가 다르면 다른 키이고 시도를 모르면 묶지 않는다`() {
        assertThat(FestivalSeriesKey.of("빛축제", "서울특별시 중구", null)).isEqualTo("SEOUL:빛축제")
        assertThat(FestivalSeriesKey.of("빛축제", "부산광역시 해운대구", null)).isEqualTo("BUSAN:빛축제")
        assertThat(FestivalSeriesKey.of("빛축제", null, null)).isNull()
        assertThat(FestivalSeriesKey.of("빛축제", "어딘가 중구", null)).isNull()
    }

    @Test
    fun `더 긴 숫자 안의 연도와 회차는 지우지 않는다`() {
        assertThat(FestivalSeriesKey.of("12000보 걷기 축제", "서울 중구", null)).isEqualTo("SEOUL:12000보걷기축제")
        assertThat(FestivalSeriesKey.of("제12회 12000보 걷기 축제", "서울 중구", null)).isEqualTo("SEOUL:12000보걷기축제")
    }

    @Test
    fun `회차와 연도를 빼면 남는 글자가 없을 때는 원래 이름을 쓴다`() {
        assertThat(FestivalSeriesKey.of("2026", "서울 중구", null)).isEqualTo("SEOUL:2026")
    }
}
