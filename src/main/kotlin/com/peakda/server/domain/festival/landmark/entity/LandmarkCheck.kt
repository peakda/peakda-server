package com.peakda.server.domain.festival.landmark.entity

import com.peakda.server.common.persistence.BaseTimeEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "festival_landmark_checks")
class LandmarkCheck(
    @Column(name = "festival_id", nullable = false)
    val festivalId: Long,

    @Column(name = "sort_order", nullable = false)
    val sortOrder: Int,

    @Column(name = "title", nullable = false, columnDefinition = "TEXT")
    val title: String,

    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    val body: String,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    var id: Long? = null
        protected set
}
