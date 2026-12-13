package com.peakda.server.domain.cardnews.presentation.response

import com.peakda.server.domain.cardnews.application.CardNewsSpotView
import com.peakda.server.domain.seasonal.entity.BloomStatus
import io.swagger.v3.oas.annotations.media.Schema
import java.time.LocalDate

@Schema(description = "카드뉴스 연결 명소")
data class CardNewsSpotResponse(
    @field:Schema(description = "칩 순서(1부터)", example = "1")
    val chipOrder: Int,

    @field:Schema(description = "명소 id", example = "100")
    val spotId: Long,

    @field:Schema(description = "명소 이름", example = "속초 엑스포 타워")
    val name: String,

    @field:Schema(description = "시·도 약칭과 시군구. 주소에서 시·도를 알 수 없으면 null", example = "강원 속초시")
    val region: String?,

    @field:Schema(description = "전체 주소", example = "강원특별자치도 속초시 엑스포로 72")
    val address: String?,

    @field:Schema(
        description = "명소 사진 URL. 관광공사 썸네일을 먼저 쓰고, 없으면 최근 공개 방문 기록의 사진. 둘 다 없으면 null",
        example = "https://img.peakda.kr/spots/100/thumbnail.jpg",
    )
    val thumbnailUrl: String?,

    @field:Schema(description = "위도", example = "38.19")
    val latitude: Double,

    @field:Schema(description = "경도", example = "128.6")
    val longitude: Double,

    @field:Schema(description = "노출 여부. false 면 관리자가 숨기거나 노출 조건에서 빠진 명소다", example = "true")
    val visible: Boolean,

    @field:Schema(description = "명소 목록과 같은 대표 개화 상태. 개화 추정이 없으면 null", example = "PEAK")
    val status: BloomStatus?,

    @field:Schema(description = "로그인 사용자의 찜 여부. 비로그인은 false", example = "false")
    val favorited: Boolean,

    @field:Schema(description = "로그인 사용자의 알림 여부. 비로그인은 false", example = "false")
    val notifyEnabled: Boolean,

    @field:Schema(
        description = "가장 최근 공개 방문 기록의 방문일(KST). 방문일이 없는 기록은 작성일. 공개 방문 기록이 없으면 null",
        example = "2026-12-10",
    )
    val latestRecordDate: LocalDate?,

    @field:Schema(description = "점등 시간, 운영 기간 등의 출처 문구. 없으면 null")
    val sourceNote: String?,

    @field:Schema(description = "출처를 확인한 날짜. 없으면 null", example = "2026-12-08")
    val checkedOn: LocalDate?,
) {
    companion object {
        fun from(view: CardNewsSpotView) = CardNewsSpotResponse(
            chipOrder = view.link.chipOrder,
            spotId = view.link.spotId,
            name = view.spot.name,
            region = view.region,
            address = view.spot.address,
            thumbnailUrl = view.thumbnailUrl,
            latitude = view.spot.latitude,
            longitude = view.spot.longitude,
            visible = view.spot.visible,
            status = view.status,
            favorited = view.favorited,
            notifyEnabled = view.notifyEnabled,
            latestRecordDate = view.latestRecordDate,
            sourceNote = view.link.sourceNote,
            checkedOn = view.link.checkedOn,
        )
    }
}
