package com.peakda.server.domain.winter.presentation.response

import com.peakda.server.domain.winter.application.WinterCouponEntryView
import com.peakda.server.domain.winter.application.WinterCouponStatus
import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

@Schema(description = "내 쿠폰 응모")
data class WinterCouponEntryResponse(
    @field:Schema(description = "인스타그램 아이디. 보관 기간이 지나 지웠으면 null", example = "peakda.friend", nullable = true)
    val instagramId: String?,

    @field:Schema(description = "가린 휴대폰 번호. 보관 기간이 지나 지웠으면 null", example = "010-****-5678", nullable = true)
    val maskedPhone: String?,

    @field:Schema(description = "응모 상태. 발표 전에는 당첨 여부를 주지 않는다", example = "CHECKING")
    val status: WinterCouponStatus,

    @field:Schema(description = "마지막으로 낸 시각", example = "2027-01-10T03:00:00Z")
    val submittedAt: Instant,

    @field:Schema(description = "동의한 개인정보 문구의 버전. 지금 문구와 다르면 고칠 때 다시 동의를 받는다", example = "v1")
    val consentVersion: String,

    @field:Schema(description = "응모 내용을 고칠 수 있는지", example = "true")
    val entryEditable: Boolean,

    @field:Schema(description = "받을 번호를 고칠 수 있는지", example = "true")
    val phoneEditable: Boolean,
) {
    companion object {
        fun from(view: WinterCouponEntryView): WinterCouponEntryResponse = WinterCouponEntryResponse(
            instagramId = view.instagramId,
            maskedPhone = view.maskedPhone,
            status = view.status,
            submittedAt = view.submittedAt,
            consentVersion = view.consentVersion,
            entryEditable = view.entryEditable,
            phoneEditable = view.phoneEditable,
        )
    }
}
