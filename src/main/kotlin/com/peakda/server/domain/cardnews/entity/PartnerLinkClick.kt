package com.peakda.server.domain.cardnews.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "partner_link_clicks")
class PartnerLinkClick(
    @Column(name = "link_id", nullable = false)
    val linkId: Long,

    @Column(name = "card_news_id", nullable = false)
    val cardNewsId: Long,

    @Column(name = "device_id", nullable = false, columnDefinition = "TEXT")
    val deviceId: String,

    @Column(name = "clicked_at", nullable = false)
    val clickedAt: Instant,
) {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    var id: Long? = null
        protected set
}
