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
@Table(name = "festival_landmark_sources")
class LandmarkSource(
    @Column(name = "festival_id", nullable = false)
    val festivalId: Long,

    @Column(name = "sort_order", nullable = false)
    val sortOrder: Int,

    @Column(name = "name", nullable = false, columnDefinition = "TEXT")
    val name: String,

    @Column(name = "url", nullable = false, columnDefinition = "TEXT")
    val url: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, columnDefinition = "TEXT")
    val sourceType: LandmarkSourceType,

    @Column(name = "verified_on", nullable = false)
    val verifiedOn: LocalDate,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    var id: Long? = null
        protected set
}
