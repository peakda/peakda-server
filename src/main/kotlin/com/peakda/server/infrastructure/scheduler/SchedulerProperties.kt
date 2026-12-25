package com.peakda.server.infrastructure.scheduler

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration
import java.time.LocalDate

@ConfigurationProperties(prefix = "external.scheduler")
data class SchedulerProperties(
    val enabled: Boolean = false,
    val kto: KtoSchedulerProps = KtoSchedulerProps(),
    val kma: KmaSchedulerProps = KmaSchedulerProps(),
    val pubdata: PubdataSchedulerProps = PubdataSchedulerProps(),
    val seasonal: SeasonalSchedulerProps = SeasonalSchedulerProps(),
    val notification: NotificationSchedulerProps = NotificationSchedulerProps(),
    val winter: WinterSchedulerProps = WinterSchedulerProps(),
) {
    data class JobProps(
        val cron: String = "",
        val enabled: Boolean = true,
    )

    data class FixedDelayJobProps(
        val fixedDelay: String = "30s",
        val enabled: Boolean = true,
    )

    data class VilageFcstJobProps(
        val cron: String = "",
        val enabled: Boolean = true,
        val grids: List<Grid> = emptyList(),
        /** [grids] 외에 계절 명소 격자를 최대 몇 개까지 더 수집할지. 격자당 하루 8회 호출한다. */
        val maxAttractionGrids: Int = 100,
    ) {
        data class Grid(
            val name: String = "",
            val nx: Int = 0,
            val ny: Int = 0,
        )
    }

    data class AsosDalyJobProps(
        val cron: String = "",
        val enabled: Boolean = true,
        /** 관측 이력이 전혀 없는 지점을 이 날짜부터 백필한다. 카테고리별 누적 시작일과 무관하게 연초부터 보관한다. */
        val backfillFrom: LocalDate = LocalDate.of(2026, 1, 1),
        /** 1회 실행당 지점별 최대 조회 일수. 첫 실행이 과도하게 커지는 것을 막는다. */
        val maxBackfillDays: Long = 400,
        /** 종관관측 지점번호 목록. */
        val stations: List<String> = emptyList(),
    )

    data class OperatingInfoJobProps(
        val cron: String = "",
        val enabled: Boolean = true,
        /** 1회 실행당 운영 정보를 받을 최대 명소 수. 명소당 국문 관광정보를 2회 호출한다. */
        val maxAttractions: Int = 4000,
    )

    data class ThumbnailCheckJobProps(
        val cron: String = "",
        val enabled: Boolean = true,
        /** 1회 실행당 썸네일 URL 을 확인할 최대 명소 수. 관광공사 이미지 서버에 명소당 1회 요청한다. */
        val maxAttractions: Int = 3000,
        /** 확인한 지 이 기간이 지난 썸네일은 다시 확인한다. */
        val recheckAfter: Duration = Duration.ofDays(30),
    )

    data class KtoSchedulerProps(
        val korService: JobProps = JobProps(),
        val durunubi: JobProps = JobProps(),
        val tatsCnctr: JobProps = JobProps(),
        val congestionLink: JobProps = JobProps(),
        val dataLab: JobProps = JobProps(),
        val photo: JobProps = JobProps(),
        val operatingInfo: OperatingInfoJobProps = OperatingInfoJobProps(),
        val thumbnailCheck: ThumbnailCheckJobProps = ThumbnailCheckJobProps(),
    )

    data class KmaSchedulerProps(
        val vilageFcst: VilageFcstJobProps = VilageFcstJobProps(),
        val midFcst: JobProps = JobProps(),
        val forecastAreaMapping: JobProps = JobProps(),
        val asosDaly: AsosDalyJobProps = AsosDalyJobProps(),
        val flowerObservation: JobProps = JobProps(),
    )

    data class PubdataSchedulerProps(
        val festival: JobProps = JobProps(),
    )

    data class SeasonalSchedulerProps(
        val attractionBloomTagging: JobProps = JobProps(),
        val attractionStationMapping: JobProps = JobProps(),
        val bloomEstimate: JobProps = JobProps(),
    )

    data class NotificationSchedulerProps(
        val bloomTimingAlert: JobProps = JobProps(),
        val noticeDispatch: FixedDelayJobProps = FixedDelayJobProps(),
        val launchAlertDispatch: FixedDelayJobProps = FixedDelayJobProps(),
        val deviceTokenCleanup: JobProps = JobProps(),
    )

    data class WinterSchedulerProps(
        val notificationDispatch: FixedDelayJobProps = FixedDelayJobProps(),
        val couponCleanup: JobProps = JobProps(),
    )
}
