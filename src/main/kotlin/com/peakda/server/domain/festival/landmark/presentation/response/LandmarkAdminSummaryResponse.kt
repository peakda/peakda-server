package com.peakda.server.domain.festival.landmark.presentation.response

import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.landmark.entity.LandmarkEndDateStatus
import com.peakda.server.domain.festival.landmark.entity.LandmarkPlaceType
import com.peakda.server.domain.festival.landmark.entity.LandmarkStoreType
import com.peakda.server.domain.festival.landmark.application.LandmarkAdminSummaryView
import io.swagger.v3.oas.annotations.media.Schema
import java.time.LocalDate

@Schema(description = "관리자 트리·일출 명소 목록 행")
data class LandmarkAdminSummaryResponse(
    @field:Schema(description = "명소(축제) id", example = "20886")
    val festivalId: Long,

    @field:Schema(description = "종류. TREE(트리 명소)·SUNRISE(일출 명소)", example = "TREE")
    val kind: FestivalKind,

    @field:Schema(description = "명소 이름", example = "롯데백화점 본점")
    val name: String,

    @field:Schema(description = "지역 표시. 없으면 null", example = "서울 중구")
    val regionLabel: String?,

    @field:Schema(description = "트리 장소 유형. OUTDOOR·COMMERCIAL·STORE. 일출이거나 미입력이면 null", example = "COMMERCIAL")
    val placeType: LandmarkPlaceType?,

    @field:Schema(description = "매장 유형 뱃지. CAFE·RESTAURANT·SHOP. 매장이 아니면 null", example = "CAFE")
    val storeType: LandmarkStoreType?,

    @field:Schema(description = "공개 상태. DRAFT(임시 저장)·PUBLISHED(공개)", example = "PUBLISHED")
    val status: FestivalEditorialStatus,

    @field:Schema(description = "트리 전시 시작일. 일출이면 null", example = "2026-10-30")
    val startsOn: LocalDate?,

    @field:Schema(description = "트리 전시 종료일. 일출이거나 미정이면 null", example = "2026-12-31")
    val endsOn: LocalDate?,

    @field:Schema(description = "트리 종료일 상태. CONFIRMED·ESTIMATED·UNDECIDED. 일출이면 null", example = "CONFIRMED")
    val endDateStatus: LandmarkEndDateStatus?,

    @field:Schema(description = "출처 확인일 중 가장 최근 날짜. 출처가 없으면 null", example = "2026-11-29")
    val lastVerifiedOn: LocalDate?,

    @field:Schema(description = "재확인 필요 여부(확인일 30일 경과·없음 또는 종료일 추정·미정)", example = "false")
    val needsRecheck: Boolean,

    @field:Schema(description = "종료 임박(14일 이내)이면 종료까지 남은 일수, 아니면 null", example = "12")
    val endsInDays: Long?,
) {
    companion object {
        fun from(view: LandmarkAdminSummaryView): LandmarkAdminSummaryResponse = LandmarkAdminSummaryResponse(
            festivalId = view.festivalId,
            kind = view.kind,
            name = view.name,
            regionLabel = view.regionLabel,
            placeType = view.placeType,
            storeType = view.storeType,
            status = view.status,
            startsOn = view.startsOn,
            endsOn = view.endsOn,
            endDateStatus = view.endDateStatus,
            lastVerifiedOn = view.lastVerifiedOn,
            needsRecheck = view.needsRecheck,
            endsInDays = view.endsInDays,
        )
    }
}
