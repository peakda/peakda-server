package com.peakda.server.domain.festival.landmark.presentation.response

import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.entity.LandmarkDateRuleType
import com.peakda.server.domain.festival.landmark.entity.LandmarkEndDateStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkLightingStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkParkingFee
import com.peakda.server.domain.festival.landmark.entity.LandmarkPlaceType
import com.peakda.server.domain.festival.landmark.entity.LandmarkPreDawnEntry
import com.peakda.server.domain.festival.landmark.entity.LandmarkSourceType
import com.peakda.server.domain.festival.landmark.entity.LandmarkStoreType
import com.peakda.server.domain.festival.landmark.entity.LandmarkUsageCondition
import com.peakda.server.domain.festival.landmark.application.LandmarkAdminDetailView
import io.swagger.v3.oas.annotations.media.Schema
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

@Schema(description = "관리자 트리·일출 명소 등록 폼 값")
data class LandmarkAdminDetailResponse(
    @field:Schema(description = "명소(축제) id", example = "20886")
    val festivalId: Long,

    @field:Schema(description = "종류. TREE·SUNRISE", example = "SUNRISE")
    val kind: FestivalKind,

    @field:Schema(description = "공개 상태. DRAFT·PUBLISHED", example = "DRAFT")
    val status: FestivalEditorialStatus,

    @field:Schema(description = "마지막으로 공개한 시각. 임시 저장이면 null")
    val publishedAt: Instant?,

    @field:Schema(description = "명소 이름", example = "성산일출봉")
    val name: String,

    @field:Schema(description = "관람 지점 이름. 지도 검색어로 쓴다", example = "정상 관람 구역")
    val viewpointName: String,

    @field:Schema(description = "지역 표시", example = "제주 서귀포시")
    val regionLabel: String?,

    @field:Schema(description = "도로명 주소", example = "제주 서귀포시 성산읍 일출로 284-12")
    val roadAddress: String?,

    @field:Schema(description = "관람 지점 위도", example = "33.4581")
    val latitude: Double?,

    @field:Schema(description = "관람 지점 경도", example = "126.9425")
    val longitude: Double?,

    @field:Schema(description = "TourAPI contentid", example = "126439")
    val tourApiContentId: String?,

    @field:Schema(description = "연결된 기록 스팟 id. 없으면 null", example = "1024")
    val spotId: Long?,

    @field:Schema(description = "일출: 해 뜨기 전 입장. ALLOWED·NOT_ALLOWED·UNKNOWN. 트리면 null", example = "UNKNOWN")
    val preDawnEntry: LandmarkPreDawnEntry?,

    @field:Schema(description = "트리 장소 유형", example = "STORE")
    val placeType: LandmarkPlaceType?,

    @field:Schema(description = "매장 유형 뱃지", example = "CAFE")
    val storeType: LandmarkStoreType?,

    @field:Schema(description = "트리 전시 시작일. 일출이면 null", example = "2026-11-20")
    val startsOn: LocalDate?,

    @field:Schema(description = "트리 전시 종료일", example = "2027-01-04")
    val endsOn: LocalDate?,

    @field:Schema(description = "트리 종료일 상태", example = "CONFIRMED")
    val endDateStatus: LandmarkEndDateStatus?,

    @field:Schema(description = "트리 점등 상태", example = "UNCONFIRMED")
    val lightingStatus: LandmarkLightingStatus?,

    @field:Schema(description = "점등 시각", example = "17:00")
    val lightsOnAt: LocalTime?,

    @field:Schema(description = "소등 시각", example = "23:00")
    val lightsOffAt: LocalTime?,

    @field:Schema(description = "점등 요일 예외", example = "금·토 23:00까지")
    val lightingNote: String?,

    @field:Schema(description = "운영·영업 시간 문구", example = "11월~2월 06:00~18:00 (매표 마감 17:00)")
    val operatingHours: String?,

    @field:Schema(description = "매장 쉬는 요일", example = "[\"TUESDAY\"]")
    val closedWeekdays: List<DayOfWeek>,

    @field:Schema(description = "정기 휴무 문구", example = "매월 첫 월요일")
    val closedDaysNote: String?,

    @field:Schema(description = "무료 여부", example = "false")
    val freeAdmission: Boolean,

    @field:Schema(description = "요금 문구", example = "성인 5,000원 · 청소년·군인·어린이 2,500원")
    val admissionFee: String?,

    @field:Schema(description = "매장 이용 조건", example = "[\"ORDER_REQUIRED\"]")
    val usageConditions: List<LandmarkUsageCondition>,

    @field:Schema(description = "소개(2문장 이하)")
    val intro: String?,

    @field:Schema(description = "이렇게 즐겨보세요·주요 볼거리(최대 3개)")
    val tips: List<TextItem>,

    @field:Schema(description = "방문 전 확인")
    val checks: List<TextItem>,

    @field:Schema(description = "대표 사진. 배열 순서가 노출 순서다")
    val photos: List<Photo>,

    @field:Schema(description = "사진 크레딧", example = "ⓒ 비짓제주")
    val photoCredit: String?,

    @field:Schema(description = "주차장 이름")
    val parkingName: String?,

    @field:Schema(description = "주차장 주소")
    val parkingAddress: String?,

    @field:Schema(description = "주차 요금. FREE·PAID·UNKNOWN")
    val parkingFee: LandmarkParkingFee?,

    @field:Schema(description = "주차 메모")
    val parkingNote: String?,

    @field:Schema(description = "대중교통")
    val transit: String?,

    @field:Schema(description = "기간 메모", example = "해돋이 7:42. 새해 아침 행사는 7~8시예요.")
    val periodNote: String?,

    @field:Schema(description = "장소 메모. 관람 지점 아래에 보인다", example = "주소는 산 아래 탐방지원센터예요. 정상까지 1.9km 더 올라가요.")
    val placeNote: String?,

    @field:Schema(description = "운영 시간 메모", example = "기상특보가 나오면 탐방로가 닫힐 수 있어요.")
    val operatingHoursNote: String?,

    @field:Schema(description = "요금 메모", example = "주차비만 내면 돼요.")
    val admissionFeeNote: String?,

    @field:Schema(description = "주의사항", example = "아이젠과 헤드랜턴은 필수예요")
    val caution: String?,

    @field:Schema(description = "주의사항 메모", example = "정해진 탐방로만 걸으세요.")
    val cautionNote: String?,

    @field:Schema(description = "자가 차량. 줄을 바꾸면 항목이 나뉜다", example = "의상대주차장")
    val directionsCar: String?,

    @field:Schema(description = "날짜 예외")
    val dateRules: List<DateRule>,

    @field:Schema(description = "연결 행사")
    val events: List<Event>,

    @field:Schema(description = "출처")
    val sources: List<Source>,
) {
    @Schema(name = "LandmarkAdminTextItemResponse", description = "제목·설명 항목")
    data class TextItem(
        @field:Schema(description = "제목", example = "정상까지 오를 시간부터 계산해요")
        val title: String,

        @field:Schema(description = "설명", example = "매표와 계단 30~40분을 포함해 출발 시각을 정해요")
        val body: String,
    )

    @Schema(name = "LandmarkAdminPhotoResponse", description = "대표 사진")
    data class Photo(
        @field:Schema(description = "object key", example = "curations/2026-12/uuid/main.webp")
        val imageKey: String,

        @field:Schema(description = "미리보기 URL")
        val previewUrl: String?,
    )

    @Schema(name = "LandmarkAdminDateRuleResponse", description = "날짜 예외")
    data class DateRule(
        @field:Schema(description = "시작일", example = "2027-01-01")
        val startsOn: LocalDate,

        @field:Schema(description = "종료일(하루면 시작일과 같다)", example = "2027-01-01")
        val endsOn: LocalDate,

        @field:Schema(description = "유형", example = "RESERVATION_REQUIRED")
        val ruleType: LandmarkDateRuleType,

        @field:Schema(description = "내용", example = "신청 확정자만 주차장 입차·일출 등반")
        val content: String,

        @field:Schema(description = "대신 볼 곳·방법", example = "광치기해변")
        val alternative: String?,
    )

    @Schema(name = "LandmarkAdminEventResponse", description = "연결 행사")
    data class Event(
        @field:Schema(description = "행사(축제) id", example = "3021")
        val festivalId: Long,

        @field:Schema(description = "행사 이름", example = "제34회 성산일출축제")
        val name: String,

        @field:Schema(description = "행사 시작일", example = "2026-12-31")
        val startsOn: LocalDate?,

        @field:Schema(description = "행사 종료일", example = "2027-01-01")
        val endsOn: LocalDate?,
    )

    @Schema(name = "LandmarkAdminSourceResponse", description = "출처")
    data class Source(
        @field:Schema(description = "이름", example = "비짓제주 · 성산일출봉")
        val name: String,

        @field:Schema(description = "URL", example = "https://www.visitjeju.net/")
        val url: String,

        @field:Schema(description = "성격. OFFICIAL·FACILITY·EVENT·STORE·ARTICLE", example = "OFFICIAL")
        val sourceType: LandmarkSourceType,

        @field:Schema(description = "확인일", example = "2026-12-15")
        val verifiedOn: LocalDate,
    )

    companion object {
        fun from(view: LandmarkAdminDetailView): LandmarkAdminDetailResponse = LandmarkAdminDetailResponse(
            festivalId = view.festivalId,
            kind = view.kind,
            status = view.status,
            publishedAt = view.publishedAt,
            name = view.name,
            viewpointName = view.viewpointName,
            regionLabel = view.regionLabel,
            roadAddress = view.roadAddress,
            latitude = view.latitude,
            longitude = view.longitude,
            tourApiContentId = view.tourApiContentId,
            spotId = view.spotId,
            preDawnEntry = view.preDawnEntry,
            placeType = view.placeType,
            storeType = view.storeType,
            startsOn = view.startsOn,
            endsOn = view.endsOn,
            endDateStatus = view.endDateStatus,
            lightingStatus = view.lightingStatus,
            lightsOnAt = view.lightsOnAt,
            lightsOffAt = view.lightsOffAt,
            lightingNote = view.lightingNote,
            operatingHours = view.operatingHours,
            closedWeekdays = view.closedWeekdays,
            closedDaysNote = view.closedDaysNote,
            freeAdmission = view.freeAdmission,
            admissionFee = view.admissionFee,
            usageConditions = view.usageConditions,
            intro = view.intro,
            tips = view.tips.map { it.toTextItem() },
            checks = view.checks.map { it.toTextItem() },
            photos = view.photos.map { Photo(it.imageKey, it.previewUrl) },
            photoCredit = view.photoCredit,
            parkingName = view.parkingName,
            parkingAddress = view.parkingAddress,
            parkingFee = view.parkingFee,
            parkingNote = view.parkingNote,
            transit = view.transit,
            periodNote = view.periodNote,
            placeNote = view.placeNote,
            operatingHoursNote = view.operatingHoursNote,
            admissionFeeNote = view.admissionFeeNote,
            caution = view.caution,
            cautionNote = view.cautionNote,
            directionsCar = view.directionsCar,
            dateRules = view.dateRules.map { DateRule(it.startsOn, it.endsOn, it.ruleType, it.content, it.alternative) },
            events = view.events.map { Event(it.festivalId, it.name, it.startsOn, it.endsOn) },
            sources = view.sources.map { Source(it.name, it.url, it.sourceType, it.verifiedOn) },
        )

        private fun LandmarkAdminDetailView.TextItem.toTextItem(): TextItem = TextItem(title, body)
    }
}
