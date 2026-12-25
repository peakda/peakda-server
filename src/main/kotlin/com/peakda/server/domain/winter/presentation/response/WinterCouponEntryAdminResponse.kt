package com.peakda.server.domain.winter.presentation.response

import com.peakda.server.domain.winter.application.WinterCouponEntryAdminView
import com.peakda.server.domain.winter.entity.WinterCouponReviewStatus
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(description = "백오피스 겨울 쿠폰 응모")
data class WinterCouponEntryAdminResponse(
    @field:Schema(description = "응모 id", example = "12")
    val id: Long,

    @field:Schema(description = "응모자 id", example = "42")
    val userId: Long,

    @field:Schema(description = "응모자 닉네임", example = "예림", nullable = true)
    val nickname: String?,

    @field:Schema(description = "인스타그램 아이디. 지웠으면 null", example = "peakda.friend", nullable = true)
    val instagramId: String?,

    @field:Schema(description = "휴대폰 번호. 당첨자만 전부 보이고 나머지는 가린다. 지웠으면 null", example = "010-****-5678", nullable = true)
    val phone: String?,

    @field:Schema(description = "확인 상태", example = "CHECKING")
    val reviewStatus: WinterCouponReviewStatus,

    @field:Schema(description = "추첨으로 뽑혔는지", example = "false")
    val winner: Boolean,

    @field:Schema(description = "마지막으로 낸 시각. 확인 요청에 그대로 보낸다", example = "2027-01-10T03:00:00Z")
    val submittedAt: Instant,

    @field:Schema(description = "쿠폰을 보낸 시각", nullable = true)
    val couponSentAt: Instant?,

    @field:Schema(description = "개인정보를 지운 시각", nullable = true)
    val purgedAt: Instant?,
) {
    companion object {
        fun from(view: WinterCouponEntryAdminView): WinterCouponEntryAdminResponse = WinterCouponEntryAdminResponse(
            id = view.id,
            userId = view.userId,
            nickname = view.nickname,
            instagramId = view.instagramId,
            phone = view.phone,
            reviewStatus = view.reviewStatus,
            winner = view.winner,
            submittedAt = view.submittedAt,
            couponSentAt = view.couponSentAt,
            purgedAt = view.purgedAt,
        )
    }
}
