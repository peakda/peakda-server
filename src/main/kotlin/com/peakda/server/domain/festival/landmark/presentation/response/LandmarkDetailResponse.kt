package com.peakda.server.domain.festival.landmark.presentation.response

import com.peakda.server.domain.festival.landmark.application.LandmarkDetailView
import com.peakda.server.domain.festival.landmark.entity.LandmarkDateRuleType
import com.peakda.server.domain.festival.landmark.entity.LandmarkEndDateStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkLightingStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkParkingFee
import com.peakda.server.domain.festival.landmark.entity.LandmarkPlaceType
import com.peakda.server.domain.festival.landmark.entity.LandmarkPreDawnEntry
import com.peakda.server.domain.festival.landmark.entity.LandmarkSourceType
import com.peakda.server.domain.festival.landmark.entity.LandmarkStoreType
import com.peakda.server.domain.festival.landmark.entity.LandmarkUsageCondition
import io.swagger.v3.oas.annotations.media.Schema
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@Schema(
    description = "트리·일출 명소 정보. 관람 지점 이름은 venue, 소개는 editorial.hook, 운영 시간·요금·대중교통은 " +
        "editorial.operatingHours·admissionFee·directionsTransit, 즐기는 법·주요 볼거리는 editorial.highlights 를 쓴다",
)
data class LandmarkDetailResponse(
    @field:Schema(description = "찜과 기록에 쓰는 스팟 id. 연결된 공개 스팟이 없으면 null", example = "1024")
    val spotId: Long?,

    @field:Schema(description = "지역 표시. 없으면 null", example = "제주 서귀포시")
    val regionLabel: String?,

    @field:Schema(description = "일출: 해 뜨기 전 입장. ALLOWED·NOT_ALLOWED·UNKNOWN. 트리면 null", example = "UNKNOWN")
    val preDawnEntry: LandmarkPreDawnEntry?,

    @field:Schema(description = "트리 장소 유형. OUTDOOR·COMMERCIAL·STORE. 일출이면 null", example = "STORE")
    val placeType: LandmarkPlaceType?,

    @field:Schema(description = "매장 유형 뱃지. CAFE·RESTAURANT·SHOP. 매장이 아니면 null", example = "CAFE")
    val storeType: LandmarkStoreType?,

    @field:Schema(
        description = "트리 종료일 상태. CONFIRMED·ESTIMATED·UNDECIDED. ESTIMATED·UNDECIDED 면 화면에서 전시 상태와 종료 D-day 를 숨긴다",
        example = "CONFIRMED",
    )
    val endDateStatus: LandmarkEndDateStatus?,

    @field:Schema(
        description = "트리 점등 상태. CONFIRMED(시각 확인)·UNCONFIRMED·ALWAYS(운영 시간 내내)",
        example = "CONFIRMED",
    )
    val lightingStatus: LandmarkLightingStatus?,

    @field:Schema(description = "점등 시각. 점등 확인이 아니면 null", example = "17:00:00", type = "string")
    val lightsOnAt: LocalTime?,

    @field:Schema(description = "소등 시각. 점등 확인이 아니면 null", example = "23:00:00", type = "string")
    val lightsOffAt: LocalTime?,

    @field:Schema(description = "점등 요일 예외 문구. 없으면 null", example = "금·토 23:00까지")
    val lightingNote: String?,

    @field:Schema(description = "매장 쉬는 요일", example = "[\"TUESDAY\"]")
    val closedWeekdays: List<DayOfWeek>,

    @field:Schema(description = "정기 휴무 문구. 없으면 null", example = "매월 첫 월요일")
    val closedDaysNote: String?,

    @field:Schema(description = "무료 여부", example = "false")
    val freeAdmission: Boolean,

    @field:Schema(description = "매장 이용 조건. ORDER_REQUIRED·FREE_VIEWING·VISIBLE_OUTSIDE", example = "[\"ORDER_REQUIRED\"]")
    val usageConditions: List<LandmarkUsageCondition>,

    @field:Schema(description = "방문 전 확인")
    val checks: List<Check>,

    @field:Schema(description = "대표 사진 URL. 노출 순서대로다", example = "[\"https://img.peakda.kr/landmarks/main.webp\"]")
    val photoUrls: List<String>,

    @field:Schema(description = "사진 크레딧. 없으면 null", example = "ⓒ 비짓제주")
    val photoCredit: String?,

    @field:Schema(description = "주차장 이름. 없으면 null", example = "성산일출봉 공용주차장")
    val parkingName: String?,

    @field:Schema(description = "주차장 주소. 없으면 null", example = "일출로 284-12 일대")
    val parkingAddress: String?,

    @field:Schema(description = "주차 요금. FREE·PAID·UNKNOWN. 입력하지 않았으면 null", example = "FREE")
    val parkingFee: LandmarkParkingFee?,

    @field:Schema(description = "주차 메모. 없으면 null", example = "차를 세우는 곳과 정상은 떨어져 있어요")
    val parkingNote: String?,

    @field:Schema(description = "오늘 이후에 남은 날짜 예외. 시작일 순이다")
    val dateRules: List<LandmarkDateRuleResponse>,

    @field:Schema(description = "행사 배너. 기간 중이거나 30일 안에 시작하는 연결 행사만 준다")
    val events: List<Event>,

    @field:Schema(description = "출처")
    val sources: List<Source>,
) {
    @Schema(name = "LandmarkCheckResponse", description = "방문 전 확인 항목")
    data class Check(
        @field:Schema(description = "제목", example = "새해 정상 개방은 따로 공지해요")
        val title: String,

        @field:Schema(description = "설명", example = "해맞이 행사일엔 입장·주차 조건이 달라져요")
        val body: String,
    )

    @Schema(name = "LandmarkEventResponse", description = "연결 행사")
    data class Event(
        @field:Schema(description = "축제 id. 축제 상세로 이동할 때 쓴다", example = "3021")
        val festivalId: Long,

        @field:Schema(description = "행사 이름", example = "제34회 성산일출축제")
        val name: String,

        @field:Schema(description = "시작일", example = "2026-12-31")
        val startsOn: LocalDate,

        @field:Schema(description = "종료일. 하루 행사면 시작일과 같다", example = "2027-01-01")
        val endsOn: LocalDate,
    )

    @Schema(name = "LandmarkSourceResponse", description = "출처")
    data class Source(
        @field:Schema(description = "이름", example = "비짓제주 · 성산일출봉")
        val name: String,

        @field:Schema(description = "URL", example = "https://www.visitjeju.net/")
        val url: String,

        @field:Schema(description = "성격. 줄 제목으로 쓴다. OFFICIAL·FACILITY·EVENT·STORE·ARTICLE", example = "OFFICIAL")
        val sourceType: LandmarkSourceType,

        @field:Schema(description = "확인일", example = "2026-12-15")
        val verifiedOn: LocalDate,
    )

    companion object {
        fun from(view: LandmarkDetailView): LandmarkDetailResponse = LandmarkDetailResponse(
            spotId = view.spotId,
            regionLabel = view.regionLabel,
            preDawnEntry = view.preDawnEntry,
            placeType = view.placeType,
            storeType = view.storeType,
            endDateStatus = view.endDateStatus,
            lightingStatus = view.lightingStatus,
            lightsOnAt = view.lightsOnAt,
            lightsOffAt = view.lightsOffAt,
            lightingNote = view.lightingNote,
            closedWeekdays = view.closedWeekdays,
            closedDaysNote = view.closedDaysNote,
            freeAdmission = view.freeAdmission,
            usageConditions = view.usageConditions,
            checks = view.checks.map { Check(it.title, it.body) },
            photoUrls = view.photoUrls,
            photoCredit = view.photoCredit,
            parkingName = view.parkingName,
            parkingAddress = view.parkingAddress,
            parkingFee = view.parkingFee,
            parkingNote = view.parkingNote,
            dateRules = view.dateRules.map(LandmarkDateRuleResponse::from),
            events = view.events.map { Event(it.festivalId, it.name, it.startsOn, it.endsOn) },
            sources = view.sources.map { Source(it.name, it.url, it.sourceType, it.verifiedOn) },
        )
    }
}
