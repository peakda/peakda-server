package com.peakda.server.domain.cardnews.entity

import com.peakda.server.common.persistence.BaseTimeEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDate

@Entity
@Table(name = "card_news_spots")
class CardNewsSpot(
    @Column(name = "card_news_id", nullable = false)
    val cardNewsId: Long,

    @Column(name = "chip_order", nullable = false)
    val chipOrder: Int,

    @Column(name = "spot_id", nullable = false)
    val spotId: Long,

    @Column(name = "source_note", columnDefinition = "TEXT")
    val sourceNote: String? = null,

    @Column(name = "checked_on")
    val checkedOn: LocalDate? = null,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    var id: Long? = null
        protected set
}
