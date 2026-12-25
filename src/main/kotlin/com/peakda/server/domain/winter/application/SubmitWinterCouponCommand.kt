package com.peakda.server.domain.winter.application

import org.springframework.web.multipart.MultipartFile

/** 이미 응모했다면 [phone] 과 [capture] 를 비워 기존 값을 유지할 수 있다. */
class SubmitWinterCouponCommand(
    val userId: Long,
    val instagramId: String,
    val phone: String?,
    val consentVersion: String,
    val capture: MultipartFile?,
)
