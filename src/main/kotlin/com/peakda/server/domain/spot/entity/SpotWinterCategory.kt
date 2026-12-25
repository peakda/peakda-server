package com.peakda.server.domain.spot.entity

import com.peakda.server.common.persistence.BaseTimeEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint

@Entity
@Table(
    name = "spot_winter_categories",
    uniqueConstraints = [
        UniqueConstraint(name = "uk_spot_winter_categories_spot_category", columnNames = ["spot_id", "category"]),
    ],
    indexes = [Index(name = "ix_spot_winter_categories_category_spot", columnList = "category,spot_id")],
)
class SpotWinterCategory(
    @Column(name = "spot_id", nullable = false)
    val spotId: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, columnDefinition = "TEXT")
    val category: WinterCategory,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    var id: Long? = null
        protected set
}
