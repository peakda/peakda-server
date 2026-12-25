package com.peakda.server.domain.notification.entity

import com.peakda.server.common.persistence.BaseTimeEntity
import com.peakda.server.domain.collection.entity.CollectionFlower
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

/**
 * 꽃 단위 소식 알림 구독. 피드 작년 기록 배너의 "소식 받기"(SCR-023e)와
 * 도감 꽃별 기록 없음 화면의 "피기 시작하면 알림 받기"(SCR-024m)가 같은 구독을 쓴다.
 */
@Entity
@Table(
    name = "flower_alert_subscriptions",
    uniqueConstraints = [
        UniqueConstraint(name = "uk_flower_alert_subscriptions_user_flower", columnNames = ["user_id", "flower"]),
    ],
)
class FlowerAlertSubscription(
    @Column(name = "user_id", nullable = false)
    val userId: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "flower", nullable = false, columnDefinition = "TEXT")
    val flower: CollectionFlower,
) : BaseTimeEntity() {

    @Column(name = "last_notified_at")
    var lastNotifiedAt: Instant? = null
        protected set

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    var id: Long? = null
        protected set
}
