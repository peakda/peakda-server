package com.peakda.server.domain.festival.landmark.presentation.response

import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.application.LandmarkTimingView
import com.peakda.server.domain.weather.application.WeatherSky
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant
import java.time.LocalDate

@Schema(description = "고른 날짜의 트리·일출 명소 타이밍")
data class LandmarkTimingResponse(
    @field:Schema(description = "명소(축제) id", example = "20886")
    val festivalId: Long,

    @field:Schema(description = "종류. TREE·SUNRISE", example = "SUNRISE")
    val kind: FestivalKind,

    @field:Schema(description = "타이밍을 계산한 날짜(한국 시간)", example = "2027-01-01")
    val date: LocalDate,

    @field:Schema(
        description = "그날 쉬는지. 매장 쉬는 요일이거나 휴무 날짜 예외가 있으면 true. 문구로만 받은 정기 휴무(closedDaysNote)는 반영하지 않는다",
        example = "false",
    )
    val closed: Boolean,

    @field:Schema(
        description = "그날의 날짜 예외. 여러 건이면 입장 제한 > 사전 신청 > 휴무 > 운영 시간 변경 > 혼잡 > 무료 개방 순으로 첫 건만 준다. 없으면 null",
    )
    val dateRule: LandmarkDateRuleResponse?,

    @field:Schema(description = "일출 타이밍. 트리면 null")
    val sunrise: Sunrise?,

    @field:Schema(description = "점등 타이밍. 일출이면 null")
    val lighting: Lighting?,
) {
    @Schema(name = "LandmarkSunriseTimingResponse", description = "일출 타이밍. 시각은 해발 0m 기준 계산값(분 단위)")
    data class Sunrise(
        @field:Schema(description = "해 뜨는 시각. 좌표가 없으면 null", example = "2026-12-31T22:36:00Z")
        val sunriseAt: Instant?,

        @field:Schema(description = "하늘이 밝아지기 시작하는 시각(시민박명 시작). 좌표가 없으면 null", example = "2026-12-31T22:09:00Z")
        val civilDawnAt: Instant?,

        @field:Schema(description = "새벽 하늘. 단기예보가 없는 날은 중기예보 오전 하늘이다. 예보가 없으면 null", example = "CLEAR")
        val dawnSky: WeatherSky?,

        @field:Schema(
            description = "새벽 하늘 예보를 볼 수 있는 첫날(고른 날짜 - 10일). 아직 예보가 열리지 않았을 때만 주고, 첫날 아침 예보를 받기 전이면 오늘이다. 그 밖에는 null",
            example = "2026-12-22",
        )
        val dawnSkyAvailableFrom: LocalDate?,
    )

    @Schema(name = "LandmarkLightingTimingResponse", description = "점등 타이밍. 해 시각은 해발 0m 기준 계산값(분 단위)")
    data class Lighting(
        @field:Schema(description = "해 지는 시각. 좌표가 없으면 null", example = "2026-12-24T08:18:00Z")
        val sunsetAt: Instant?,

        @field:Schema(description = "하늘이 어두워지는 시각(시민박명 끝). 좌표가 없으면 null", example = "2026-12-24T08:47:00Z")
        val civilDuskAt: Instant?,

        @field:Schema(description = "점등 시각. 점등 확인이 아니면 null", example = "2026-12-24T08:00:00Z")
        val lightsOnAt: Instant?,

        @field:Schema(
            description = "소등 시각. 자정을 넘기면 다음 날이다. 점등 확인이 아니면 null",
            example = "2026-12-24T14:00:00Z",
        )
        val lightsOffAt: Instant?,
    )

    companion object {
        fun from(view: LandmarkTimingView): LandmarkTimingResponse = LandmarkTimingResponse(
            festivalId = view.festivalId,
            kind = view.kind,
            date = view.date,
            closed = view.closed,
            dateRule = view.dateRule?.let(LandmarkDateRuleResponse::from),
            sunrise = view.sunrise?.let { Sunrise(it.sunriseAt, it.civilDawnAt, it.dawnSky, it.dawnSkyAvailableFrom) },
            lighting = view.lighting?.let { Lighting(it.sunsetAt, it.civilDuskAt, it.lightsOnAt, it.lightsOffAt) },
        )
    }
}
