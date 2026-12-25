package com.peakda.server.domain.sunrise.application

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

/**
 * 해수면 기준 일출·일몰과 시민박명 시각을 NOAA 태양 위치 공식으로 계산한다. 외부 API 없이 좌표와 날짜만 쓴다.
 *
 * 대기 굴절과 태양 반지름을 더한 천정각 90.833° 에서 해의 윗부분이 지평선에 닿는 때를 일출로 본다.
 * 한국천문연구원 발표값과 1~2분 안에서 맞는다. 고도·지형은 반영하지 않는다.
 */
object SunriseCalculator {

    /** [date] (해당 지역 날짜) 의 일출 시각을 분 단위로 반올림해 돌려준다. 해가 뜨지 않는 날이면 null. */
    fun sunrise(date: LocalDate, latitude: Double, longitude: Double): Instant? =
        sunTime(date, latitude, longitude, HORIZON_ZENITH, rising = true)

    /** 하늘이 밝아지기 시작하는 때(시민박명 시작, 해가 지평선 아래 6°). */
    fun civilDawn(date: LocalDate, latitude: Double, longitude: Double): Instant? =
        sunTime(date, latitude, longitude, CIVIL_TWILIGHT_ZENITH, rising = true)

    fun sunset(date: LocalDate, latitude: Double, longitude: Double): Instant? =
        sunTime(date, latitude, longitude, HORIZON_ZENITH, rising = false)

    /** 하늘이 어두워지는 때(시민박명 끝, 해가 지평선 아래 6°). */
    fun civilDusk(date: LocalDate, latitude: Double, longitude: Double): Instant? =
        sunTime(date, latitude, longitude, CIVIL_TWILIGHT_ZENITH, rising = false)

    private fun sunTime(date: LocalDate, latitude: Double, longitude: Double, zenith: Double, rising: Boolean): Instant? {
        val julianDay = date.toEpochDay() + UNIX_EPOCH_JULIAN_DAY
        val first = minutesUtc(julianDay, latitude, longitude, zenith, rising) ?: return null
        // 첫 계산 시각의 태양 위치로 한 번 더 계산해 오차를 줄인다.
        val refined = minutesUtc(julianDay + first / MINUTES_PER_DAY, latitude, longitude, zenith, rising) ?: return null
        // [date] UTC 자정 기준 분이다. 동쪽 경도에서는 음수가 나오며(한국의 1월 1일 일출은 UTC 로 전날 22시대),
        // 그대로 더하면 [date] 현지 아침이 된다.
        return date.atStartOfDay().toInstant(ZoneOffset.UTC)
            .plusSeconds((refined * 60).roundToLong() + SECONDS_PER_HALF_MINUTE)
            .truncatedTo(ChronoUnit.MINUTES)
    }

    private fun minutesUtc(julianDay: Double, latitude: Double, longitude: Double, zenith: Double, rising: Boolean): Double? {
        val t = (julianDay - J2000) / DAYS_PER_CENTURY
        val equationOfTime = equationOfTimeMinutes(t)
        val declination = sunDeclination(t)
        val hourAngle = Math.toDegrees(hourAngle(latitude, declination, zenith) ?: return null)
        val delta = if (rising) longitude + hourAngle else longitude - hourAngle
        return NOON_MINUTES - 4.0 * delta - equationOfTime
    }

    private fun hourAngle(latitude: Double, declination: Double, zenith: Double): Double? {
        val lat = Math.toRadians(latitude)
        val arg = cos(Math.toRadians(zenith)) / (cos(lat) * cos(declination)) - tan(lat) * tan(declination)
        if (abs(arg) > 1.0) return null
        return acos(arg)
    }

    private fun geomMeanLongSun(t: Double): Double {
        val l0 = 280.46646 + t * (36000.76983 + t * 0.0003032)
        return ((l0 % 360.0) + 360.0) % 360.0
    }

    private fun geomMeanAnomalySun(t: Double): Double = 357.52911 + t * (35999.05029 - 0.0001537 * t)

    private fun eccentricityEarthOrbit(t: Double): Double = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)

    private fun sunEquationOfCenter(t: Double): Double {
        val m = Math.toRadians(geomMeanAnomalySun(t))
        return sin(m) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            sin(2 * m) * (0.019993 - 0.000101 * t) +
            sin(3 * m) * 0.000289
    }

    private fun sunApparentLong(t: Double): Double {
        val trueLong = geomMeanLongSun(t) + sunEquationOfCenter(t)
        val omega = 125.04 - 1934.136 * t
        return trueLong - 0.00569 - 0.00478 * sin(Math.toRadians(omega))
    }

    private fun obliquityCorrection(t: Double): Double {
        val seconds = 21.448 - t * (46.8150 + t * (0.00059 - t * 0.001813))
        val meanObliquity = 23.0 + (26.0 + seconds / 60.0) / 60.0
        val omega = 125.04 - 1934.136 * t
        return meanObliquity + 0.00256 * cos(Math.toRadians(omega))
    }

    /** 태양 적위 (라디안). */
    private fun sunDeclination(t: Double): Double {
        val e = Math.toRadians(obliquityCorrection(t))
        val lambda = Math.toRadians(sunApparentLong(t))
        return asin(sin(e) * sin(lambda))
    }

    /** 균시차 (분). */
    private fun equationOfTimeMinutes(t: Double): Double {
        val epsilon = Math.toRadians(obliquityCorrection(t))
        val l0 = Math.toRadians(geomMeanLongSun(t))
        val e = eccentricityEarthOrbit(t)
        val m = Math.toRadians(geomMeanAnomalySun(t))
        val y = tan(epsilon / 2.0).let { it * it }
        val value = y * sin(2 * l0) -
            2 * e * sin(m) +
            4 * e * y * sin(m) * cos(2 * l0) -
            0.5 * y * y * sin(4 * l0) -
            1.25 * e * e * sin(2 * m)
        return Math.toDegrees(value) * 4.0
    }

    private const val HORIZON_ZENITH = 90.833
    private const val CIVIL_TWILIGHT_ZENITH = 96.0
    private const val J2000 = 2451545.0
    private const val DAYS_PER_CENTURY = 36525.0
    private const val UNIX_EPOCH_JULIAN_DAY = 2440587.5
    private const val MINUTES_PER_DAY = 1440.0
    private const val NOON_MINUTES = 720.0
    private const val SECONDS_PER_HALF_MINUTE = 30L
}
