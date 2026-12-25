package com.peakda.server.domain.festival.landmark.presentation.response

import com.peakda.server.domain.festival.landmark.application.LandmarkDetailView
import com.peakda.server.domain.festival.landmark.entity.LandmarkDateRuleType
import io.swagger.v3.oas.annotations.media.Schema
import java.time.LocalDate

@Schema(description = "특정 날짜·기간에만 달라지는 운영")
data class LandmarkDateRuleResponse(
    @field:Schema(description = "시작일", example = "2027-01-01")
    val startsOn: LocalDate,

    @field:Schema(description = "종료일. 하루면 시작일과 같다", example = "2027-01-01")
    val endsOn: LocalDate,

    @field:Schema(
        description = "유형. ENTRY_RESTRICTED(입장 제한)·RESERVATION_REQUIRED(사전 신청)·CLOSED(휴무)·" +
            "HOURS_CHANGED(운영 시간 변경)·CROWDED(혼잡)·FREE_ADMISSION(무료 개방)",
        example = "RESERVATION_REQUIRED",
    )
    val ruleType: LandmarkDateRuleType,

    @field:Schema(description = "내용", example = "신청 확정자만 주차장 입차·일출 등반")
    val content: String,

    @field:Schema(description = "대신 볼 곳·방법. 없으면 null", example = "광치기해변")
    val alternative: String?,
) {
    companion object {
        fun from(rule: LandmarkDetailView.DateRule): LandmarkDateRuleResponse =
            LandmarkDateRuleResponse(rule.startsOn, rule.endsOn, rule.ruleType, rule.content, rule.alternative)
    }
}
