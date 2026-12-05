package com.peakda.server.domain.sunrise.application

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** 한국천문연구원이 발표한 2026년 1월 1일 해돋이 시각과 2분 안에서 맞는지 본다. */
class SunriseCalculatorTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource(
        "독도, 37.2417, 131.8650, 07:26",
        "울산 간절곶, 35.3590, 129.3603, 07:31",
        "포항 호미곶, 36.0767, 129.5677, 07:32",
        "강릉 정동진, 37.6905, 129.0345, 07:39",
        "서울, 37.5665, 126.9780, 07:47",
    )
    fun `새해 첫 해 시각이 천문연 발표값과 2분 안에서 맞는다`(name: String, latitude: Double, longitude: Double, expected: String) {
        val sunrise = SunriseCalculator.sunrise(NEW_YEAR, latitude, longitude)

        val local = LocalDateTime.ofInstant(sunrise, KST)
        val published = NEW_YEAR.atTime(java.time.LocalTime.parse(expected))
        assertThat(local.toLocalDate()).isEqualTo(NEW_YEAR)
        assertThat(Duration.between(published, local).abs()).isLessThanOrEqualTo(Duration.ofMinutes(2))
    }

    @Test
    fun `동쪽 명소가 먼저 해를 본다`() {
        val dokdo = SunriseCalculator.sunrise(NEW_YEAR, 37.2417, 131.8650)!!
        val seoul = SunriseCalculator.sunrise(NEW_YEAR, 37.5665, 126.9780)!!

        assertThat(dokdo).isBefore(seoul)
    }

    @Test
    fun `분 단위로 반올림한다`() {
        val sunrise = SunriseCalculator.sunrise(NEW_YEAR, 37.6905, 129.0345)!!

        assertThat(sunrise.epochSecond % 60).isZero()
    }

    @Test
    fun `극야로 해가 뜨지 않는 날은 null 이다`() {
        assertThat(SunriseCalculator.sunrise(NEW_YEAR, 80.0, 15.0)).isNull()
    }

    companion object {
        private val KST = ZoneId.of("Asia/Seoul")
        private val NEW_YEAR = LocalDate.of(2026, 1, 1)
    }
}
