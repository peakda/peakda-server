package com.peakda.server.domain.winter.presentation.response

import com.peakda.server.domain.winter.application.WinterBingoView
import com.peakda.server.domain.winter.entity.WinterMission
import com.peakda.server.domain.winter.entity.WinterTogetherRole
import com.peakda.server.domain.winter.entity.WinterType
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(description = "겨울 빙고판")
data class WinterBingoResponse(
    @field:Schema(description = "시작한 시각", example = "2026-12-24T00:00:00Z")
    val startedAt: Instant,

    @field:Schema(description = "마감 직후 시각. 이 시각부터 칸을 채울 수 없다", example = "2027-02-28T15:00:00Z")
    val endsAt: Instant,

    @field:Schema(description = "채운 칸. 채운 순서")
    val completed: List<CompletedMission>,

    @field:Schema(description = "초대를 보내고 친구를 기다리는 함께 칸", example = "[\"together_recommend\"]")
    val waiting: List<WinterMission>,

    @field:Schema(description = "축하 화면을 이미 본 줄 수", example = "0")
    val seenLineCount: Int,

    @field:Schema(description = "아직 보지 않은 함께 칸 완료 소식. 없으면 null", nullable = true)
    val togetherNotice: TogetherNotice?,
) {
    @Schema(name = "WinterBingoCompletedMission", description = "채운 칸")
    data class CompletedMission(
        @field:Schema(description = "칸", example = "together_test")
        val missionKey: WinterMission,
        @field:Schema(description = "채운 시각", example = "2026-12-25T01:00:00Z")
        val completedAt: Instant,
        @field:Schema(description = "함께 채운 친구. 혼자 채운 칸은 null", nullable = true)
        val partner: Partner?,
    )

    @Schema(name = "WinterBingoPartner", description = "함께 칸을 채운 친구")
    data class Partner(
        @field:Schema(description = "닉네임. 탈퇴한 친구는 null", example = "민지", nullable = true)
        val nickname: String?,
        @field:Schema(description = "겨울 유형. 테스트하지 않았으면 null", example = "cfm", nullable = true)
        val winterType: WinterType?,
    )

    @Schema(name = "WinterBingoTogetherNotice", description = "함께 칸 완료 소식")
    data class TogetherNotice(
        @field:Schema(description = "칸", example = "together_test")
        val missionKey: WinterMission,
        @field:Schema(description = "내 역할", example = "inviter")
        val role: WinterTogetherRole,
    )

    companion object {
        fun from(view: WinterBingoView): WinterBingoResponse = WinterBingoResponse(
            startedAt = view.startedAt,
            endsAt = view.endsAt,
            completed = view.completed.map { mission ->
                CompletedMission(mission.mission, mission.completedAt, mission.partner?.let { Partner(it.nickname, it.winterType) })
            },
            waiting = view.waiting,
            seenLineCount = view.seenLineCount,
            togetherNotice = view.togetherNotice?.let { TogetherNotice(it.mission, it.role) },
        )
    }
}
