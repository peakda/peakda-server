package com.peakda.server.domain.festival.landmark.entity

import com.peakda.server.common.persistence.BaseTimeEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDate

@Entity
@Table(name = "festival_landmark_date_rules")
class LandmarkDateRule(
    @Column(name = "festival_id", nullable = false)
    val festivalId: Long,

    @Column(name = "sort_order", nullable = false)
    val sortOrder: Int,

    @Column(name = "starts_on", nullable = false)
    val startsOn: LocalDate,

    @Column(name = "ends_on", nullable = false)
    val endsOn: LocalDate,

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false, columnDefinition = "TEXT")
    val ruleType: LandmarkDateRuleType,

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    val content: String,

    @Column(name = "alternative", columnDefinition = "TEXT")
    val alternative: String? = null,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    var id: Long? = null
        protected set
}
