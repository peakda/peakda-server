package com.peakda.server.domain.winter.entity

import com.peakda.server.common.persistence.BaseTimeEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.time.Instant

@Entity
@Table(
    name = "winter_coupon_entries",
    uniqueConstraints = [UniqueConstraint(name = "uk_winter_coupon_entries_user", columnNames = ["user_id"])],
)
class WinterCouponEntry(
    @Column(name = "user_id", nullable = false)
    val userId: Long,

    instagramId: String,
    phone: String,
    captureKey: String,
    consentVersion: String,
    submittedAt: Instant,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    var id: Long? = null
        protected set

    @Column(name = "instagram_id", columnDefinition = "TEXT")
    var instagramId: String? = instagramId
        protected set

    @Column(name = "phone", columnDefinition = "TEXT")
    var phone: String? = phone
        protected set

    @Column(name = "capture_key", columnDefinition = "TEXT")
    var captureKey: String? = captureKey
        protected set

    @Column(name = "consent_version", nullable = false, columnDefinition = "TEXT")
    var consentVersion: String = consentVersion
        protected set

    @Column(name = "consented_at", nullable = false)
    var consentedAt: Instant = submittedAt
        protected set

    @Enumerated(EnumType.STRING)
    @Column(name = "review_status", nullable = false, columnDefinition = "TEXT")
    var reviewStatus: WinterCouponReviewStatus = WinterCouponReviewStatus.CHECKING
        protected set

    @Column(name = "winner", nullable = false)
    var winner: Boolean = false
        protected set

    @Column(name = "submitted_at", nullable = false)
    var submittedAt: Instant = submittedAt
        protected set

    @Column(name = "coupon_sent_at")
    var couponSentAt: Instant? = null
        protected set

    @Column(name = "purged_at")
    var purgedAt: Instant? = null
        protected set

    val maskedPhone: String?
        get() = phone?.let { "${it.take(3)}-****-${it.takeLast(4)}" }

    /** 관리자가 확인한 아이디나 캡처가 바뀌면 다시 확인받는다. */
    fun resubmit(instagramId: String, phone: String?, captureKey: String?, consentVersion: String, now: Instant) {
        if (this.instagramId != instagramId || captureKey != null) reviewStatus = WinterCouponReviewStatus.CHECKING
        this.instagramId = instagramId
        if (phone != null) this.phone = phone
        if (captureKey != null) this.captureKey = captureKey
        this.consentVersion = consentVersion
        consentedAt = now
        submittedAt = now
    }

    fun changePhone(phone: String) {
        this.phone = phone
    }

    fun review(status: WinterCouponReviewStatus) {
        reviewStatus = status
        if (status != WinterCouponReviewStatus.CONFIRMED) winner = false
    }

    fun win() {
        winner = true
    }

    fun markCouponSent(sentAt: Instant?) {
        couponSentAt = sentAt
    }

    fun purge(now: Instant) {
        instagramId = null
        phone = null
        captureKey = null
        purgedAt = now
    }
}
