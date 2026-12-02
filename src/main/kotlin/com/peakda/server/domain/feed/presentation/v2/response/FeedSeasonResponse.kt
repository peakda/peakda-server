package com.peakda.server.domain.feed.presentation.v2.response

import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.feed.application.FeedSeasonView
import io.swagger.v3.oas.annotations.media.Schema
import java.time.LocalDate

@Schema(description = "꽃 필터의 이번 시즌 상태(SCR-023e)")
data class FeedSeasonResponse(
    @field:Schema(description = "꽃 키", example = "CAMELLIA")
    val flower: CollectionFlower,

    @field:Schema(description = "꽃 표시명", example = "동백꽃")
    val displayName: String,

    @field:Schema(
        description = "이번 시즌 시작일(평년 절정 기간 기준). 평년 기간 데이터가 없는 꽃은 null",
        example = "2026-12-01",
        nullable = true,
    )
    val seasonStart: LocalDate?,

    @field:Schema(description = "이번 시즌 종료일. 지나면 앱은 필터를 전체로 되돌린다. 없으면 null", example = "2027-03-15", nullable = true)
    val seasonEnd: LocalDate?,

    @field:Schema(description = "오늘(한국 시간)이 이번 시즌 기간 안인지", example = "true")
    val inSeason: Boolean,

    @field:Schema(
        description = "이번 시즌에 방문한 게시 기록이 있는지. false면 작년 기록 배너를 띄운다. 기간이 없으면 null",
        example = "false",
        nullable = true,
    )
    val hasCurrentSeasonRecords: Boolean?,

    @field:Schema(description = "로그인 사용자가 이 꽃 소식 알림을 구독 중인지. 비로그인은 false", example = "false")
    val alertSubscribed: Boolean,
) {
    companion object {
        fun from(view: FeedSeasonView, alertSubscribed: Boolean): FeedSeasonResponse = FeedSeasonResponse(
            flower = view.flower,
            displayName = view.flower.displayName,
            seasonStart = view.window?.start,
            seasonEnd = view.window?.end,
            inSeason = view.inSeason,
            hasCurrentSeasonRecords = view.hasCurrentSeasonRecords,
            alertSubscribed = alertSubscribed,
        )
    }
}
