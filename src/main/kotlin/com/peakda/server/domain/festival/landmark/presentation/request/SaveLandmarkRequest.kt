package com.peakda.server.domain.festival.landmark.presentation.request

import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.application.SaveLandmarkCommand
import com.peakda.server.domain.festival.landmark.application.SaveLandmarkDateRuleCommand
import com.peakda.server.domain.festival.landmark.application.SaveLandmarkNotesCommand
import com.peakda.server.domain.festival.landmark.application.SaveLandmarkSourceCommand
import com.peakda.server.domain.festival.landmark.application.SaveLandmarkTextItemCommand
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
import jakarta.validation.Valid
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@Schema(description = "트리·일출 명소 등록·수정 요청. 종류에 맞지 않는 칸은 저장하지 않는다")
data class SaveLandmarkRequest(
    @field:NotNull
    @field:Schema(description = "종류. TREE·SUNRISE", example = "SUNRISE")
    val kind: FestivalKind,

    @field:NotBlank
    @field:Size(max = 200)
    @field:Schema(description = "명소 이름", example = "성산일출봉")
    val name: String,

    @field:NotBlank
    @field:Size(max = 200)
    @field:Schema(description = "관람 지점 이름. 지도 검색어로 쓴다", example = "정상 관람 구역")
    val viewpointName: String,

    @field:Size(max = 100)
    @field:Schema(description = "지역 표시. 공개하려면 필요", example = "제주 서귀포시")
    val regionLabel: String? = null,

    @field:Size(max = 500)
    @field:Schema(description = "도로명 주소", example = "제주 서귀포시 성산읍 일출로 284-12")
    val roadAddress: String? = null,

    @field:DecimalMin("-90.0")
    @field:DecimalMax("90.0")
    @field:Schema(description = "관람 지점 위도. 경도와 함께 입력하고, 공개하려면 필요", example = "33.4581")
    val latitude: Double? = null,

    @field:DecimalMin("-180.0")
    @field:DecimalMax("180.0")
    @field:Schema(description = "관람 지점 경도", example = "126.9425")
    val longitude: Double? = null,

    @field:Size(max = 50)
    @field:Schema(description = "TourAPI contentid", example = "126439")
    val tourApiContentId: String? = null,

    @field:Schema(description = "일출: 해 뜨기 전 입장. 비우면 UNKNOWN", example = "UNKNOWN")
    val preDawnEntry: LandmarkPreDawnEntry? = null,

    @field:Schema(description = "트리: 장소 유형", example = "STORE")
    val placeType: LandmarkPlaceType? = null,

    @field:Schema(description = "트리 매장: 유형 뱃지", example = "CAFE")
    val storeType: LandmarkStoreType? = null,

    @field:Schema(description = "트리: 전시 시작일. 트리는 임시 저장에도 필요", example = "2026-11-20")
    val startsOn: LocalDate? = null,

    @field:Schema(description = "트리: 전시 종료일. 종료일 상태가 CONFIRMED 면 공개하려면 필요", example = "2027-01-04")
    val endsOn: LocalDate? = null,

    @field:Schema(description = "트리: 종료일 상태", example = "CONFIRMED")
    val endDateStatus: LandmarkEndDateStatus? = null,

    @field:Schema(description = "트리: 점등 상태", example = "UNCONFIRMED")
    val lightingStatus: LandmarkLightingStatus? = null,

    @field:Schema(description = "트리: 점등 시각. 점등 상태가 CONFIRMED 일 때만 저장", example = "17:00")
    val lightsOnAt: LocalTime? = null,

    @field:Schema(description = "트리: 소등 시각. 점등 상태가 CONFIRMED 일 때만 저장", example = "23:00")
    val lightsOffAt: LocalTime? = null,

    @field:Size(max = 200)
    @field:Schema(description = "트리: 점등 요일 예외", example = "금·토 23:00까지")
    val lightingNote: String? = null,

    @field:Size(max = 1000)
    @field:Schema(description = "운영·영업 시간 문구", example = "11월~2월 06:00~18:00 (매표 마감 17:00)")
    val operatingHours: String? = null,

    @field:Schema(description = "트리 매장: 쉬는 요일", example = "[\"TUESDAY\"]")
    val closedWeekdays: Set<DayOfWeek> = emptySet(),

    @field:Size(max = 200)
    @field:Schema(description = "정기 휴무 문구", example = "매월 첫 월요일")
    val closedDaysNote: String? = null,

    @field:Schema(description = "무료 여부", example = "false")
    val freeAdmission: Boolean = false,

    @field:Size(max = 500)
    @field:Schema(description = "요금 문구", example = "성인 5,000원 · 청소년·군인·어린이 2,500원")
    val admissionFee: String? = null,

    @field:Schema(description = "트리 매장: 이용 조건", example = "[\"ORDER_REQUIRED\"]")
    val usageConditions: Set<LandmarkUsageCondition> = emptySet(),

    @field:Size(max = 300)
    @field:Schema(description = "소개(2문장 이하)", example = "매표소에서 계단을 오르면 분화구 능선과 제주 바다가 함께 열려요.")
    val intro: String? = null,

    @field:Valid
    @field:Size(max = 3)
    @field:Schema(description = "이렇게 즐겨보세요·주요 볼거리(최대 3개)")
    val tips: List<TextItem> = emptyList(),

    @field:Valid
    @field:Size(max = 5)
    @field:Schema(description = "방문 전 확인(최대 5개)")
    val checks: List<TextItem> = emptyList(),

    @field:Size(max = 5)
    @field:Schema(description = "대표 사진 object key(이미지 업로드 usage=PHOTO). 배열 순서가 노출 순서다")
    val photoKeys: List<@NotBlank @Size(max = 500) String> = emptyList(),

    @field:Size(max = 300)
    @field:Schema(description = "사진 크레딧", example = "ⓒ 비짓제주")
    val photoCredit: String? = null,

    @field:Size(max = 100)
    @field:Schema(description = "주차장 이름", example = "성산일출봉 공용주차장")
    val parkingName: String? = null,

    @field:Size(max = 200)
    @field:Schema(description = "주차장 주소", example = "일출로 284-12 일대")
    val parkingAddress: String? = null,

    @field:Schema(description = "주차 요금", example = "FREE")
    val parkingFee: LandmarkParkingFee? = null,

    @field:Size(max = 300)
    @field:Schema(description = "주차 메모", example = "차를 세우는 곳과 정상은 떨어져 있어요")
    val parkingNote: String? = null,

    @field:Size(max = 500)
    @field:Schema(description = "대중교통", example = "성산일출봉 입구 정류장 하차 후 도보 5분")
    val transit: String? = null,

    @field:Size(max = 1000)
    @field:Schema(description = "기간 메모. null 이면 저장된 값을 두고, 빈 문자열이면 지운다", example = "해돋이 7:42. 새해 아침 행사는 7~8시예요.")
    val periodNote: String? = null,

    @field:Size(max = 1000)
    @field:Schema(description = "장소 메모. 관람 지점 아래에 보인다. null 이면 저장된 값을 두고, 빈 문자열이면 지운다", example = "주소는 산 아래 탐방지원센터예요. 정상까지 1.9km 더 올라가요.")
    val placeNote: String? = null,

    @field:Size(max = 1000)
    @field:Schema(description = "운영 시간 메모. null 이면 저장된 값을 두고, 빈 문자열이면 지운다", example = "기상특보가 나오면 탐방로가 닫힐 수 있어요.")
    val operatingHoursNote: String? = null,

    @field:Size(max = 1000)
    @field:Schema(description = "요금 메모. null 이면 저장된 값을 두고, 빈 문자열이면 지운다", example = "주차비만 내면 돼요.")
    val admissionFeeNote: String? = null,

    @field:Size(max = 1000)
    @field:Schema(description = "주의사항. null 이면 저장된 값을 두고, 빈 문자열이면 지운다", example = "아이젠과 헤드랜턴은 필수예요")
    val caution: String? = null,

    @field:Size(max = 1000)
    @field:Schema(description = "주의사항 메모. null 이면 저장된 값을 두고, 빈 문자열이면 지운다", example = "정해진 탐방로만 걸으세요.")
    val cautionNote: String? = null,

    @field:Size(max = 5000)
    @field:Schema(description = "자가 차량. 줄을 바꾸면 항목이 나뉜다. null 이면 저장된 값을 두고, 빈 문자열이면 지운다", example = "의상대주차장")
    val directionsCar: String? = null,

    @field:Valid
    @field:Size(max = 30)
    @field:Schema(description = "날짜 예외(최대 30개)")
    val dateRules: List<DateRule> = emptyList(),

    @field:Size(max = 5)
    @field:Schema(description = "연결 행사(축제 id, 최대 5개). 배열 순서가 노출 순서다", example = "[3021]")
    val eventFestivalIds: List<Long> = emptyList(),

    @field:Valid
    @field:Size(max = 10)
    @field:Schema(description = "출처(최대 10개). 공개하려면 1개 이상")
    val sources: List<Source> = emptyList(),
) {
    @Schema(name = "SaveLandmarkTextItemRequest", description = "제목·설명 항목")
    data class TextItem(
        @field:NotBlank
        @field:Size(max = 100)
        @field:Schema(description = "제목", example = "정상까지 오를 시간부터 계산해요")
        val title: String,

        @field:NotBlank
        @field:Size(max = 300)
        @field:Schema(description = "설명", example = "매표와 계단 30~40분을 포함해 출발 시각을 정해요")
        val body: String,
    )

    @Schema(name = "SaveLandmarkDateRuleRequest", description = "날짜 예외")
    data class DateRule(
        @field:NotNull
        @field:Schema(description = "시작일", example = "2027-01-01")
        val startsOn: LocalDate,

        @field:Schema(description = "종료일. 하루면 null", example = "2027-01-01")
        val endsOn: LocalDate? = null,

        @field:NotNull
        @field:Schema(description = "유형", example = "RESERVATION_REQUIRED")
        val ruleType: LandmarkDateRuleType,

        @field:NotBlank
        @field:Size(max = 200)
        @field:Schema(description = "내용", example = "신청 확정자만 주차장 입차·일출 등반")
        val content: String,

        @field:Size(max = 200)
        @field:Schema(description = "대신 볼 곳·방법", example = "광치기해변")
        val alternative: String? = null,
    )

    @Schema(name = "SaveLandmarkSourceRequest", description = "출처")
    data class Source(
        @field:NotBlank
        @field:Size(max = 100)
        @field:Schema(description = "이름", example = "비짓제주 · 성산일출봉")
        val name: String,

        @field:NotBlank
        @field:Size(max = 2000)
        @field:Pattern(regexp = "^https?://\\S+$")
        @field:Schema(description = "URL", example = "https://www.visitjeju.net/")
        val url: String,

        @field:NotNull
        @field:Schema(description = "성격. OFFICIAL(공식 안내)·FACILITY(시설 안내)·EVENT(행사 소개)·STORE(매장 안내)·ARTICLE(기사)")
        val sourceType: LandmarkSourceType,

        @field:NotNull
        @field:Schema(description = "확인일", example = "2026-12-15")
        val verifiedOn: LocalDate,
    )

    fun toCommand(): SaveLandmarkCommand = SaveLandmarkCommand(
        kind = kind,
        name = name.trim(),
        viewpointName = viewpointName.trim(),
        regionLabel = regionLabel.trimToNull(),
        roadAddress = roadAddress.trimToNull(),
        latitude = latitude,
        longitude = longitude,
        tourApiContentId = tourApiContentId.trimToNull(),
        preDawnEntry = preDawnEntry,
        placeType = placeType,
        storeType = storeType,
        startsOn = startsOn,
        endsOn = endsOn,
        endDateStatus = endDateStatus,
        lightingStatus = lightingStatus,
        lightsOnAt = lightsOnAt,
        lightsOffAt = lightsOffAt,
        lightingNote = lightingNote.trimToNull(),
        operatingHours = operatingHours.trimToNull(),
        closedWeekdays = closedWeekdays,
        closedDaysNote = closedDaysNote.trimToNull(),
        freeAdmission = freeAdmission,
        admissionFee = admissionFee.trimToNull(),
        usageConditions = usageConditions,
        intro = intro.trimToNull(),
        tips = tips.map { SaveLandmarkTextItemCommand(it.title.trim(), it.body.trim()) },
        checks = checks.map { SaveLandmarkTextItemCommand(it.title.trim(), it.body.trim()) },
        photoKeys = photoKeys.map(String::trim),
        photoCredit = photoCredit.trimToNull(),
        parkingName = parkingName.trimToNull(),
        parkingAddress = parkingAddress.trimToNull(),
        parkingFee = parkingFee,
        parkingNote = parkingNote.trimToNull(),
        transit = transit.trimToNull(),
        notes = SaveLandmarkNotesCommand(
            periodNote = periodNote?.trim(),
            placeNote = placeNote?.trim(),
            operatingHoursNote = operatingHoursNote?.trim(),
            admissionFeeNote = admissionFeeNote?.trim(),
            caution = caution?.trim(),
            cautionNote = cautionNote?.trim(),
            directionsCar = directionsCar?.trim(),
        ),
        dateRules = dateRules.map {
            SaveLandmarkDateRuleCommand(
                startsOn = it.startsOn,
                endsOn = it.endsOn ?: it.startsOn,
                ruleType = it.ruleType,
                content = it.content.trim(),
                alternative = it.alternative.trimToNull(),
            )
        },
        eventFestivalIds = eventFestivalIds,
        sources = sources.map { SaveLandmarkSourceCommand(it.name.trim(), it.url.trim(), it.sourceType, it.verifiedOn) },
    )

    private fun String?.trimToNull(): String? = this?.trim()?.ifEmpty { null }
}
