package com.peakda.server.domain.winter.application

import java.time.Instant

data class WinterCouponEntryView(
    val instagramId: String?,
    val maskedPhone: String?,
    val status: WinterCouponStatus,
    val submittedAt: Instant,
    val consentVersion: String,
    val entryEditable: Boolean,
    val phoneEditable: Boolean,
)
