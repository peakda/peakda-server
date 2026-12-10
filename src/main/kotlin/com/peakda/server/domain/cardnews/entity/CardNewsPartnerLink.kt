package com.peakda.server.domain.cardnews.entity

import com.peakda.server.common.persistence.BaseTimeEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "card_news_partner_links")
class CardNewsPartnerLink(
    @Column(name = "card_news_id", nullable = false)
    val cardNewsId: Long,

    @Column(name = "sort_order", nullable = false)
    var sortOrder: Int,

    @Column(name = "name", nullable = false, columnDefinition = "TEXT")
    var name: String,

    @Column(name = "button_text", nullable = false, columnDefinition = "TEXT")
    var buttonText: String,

    @Column(name = "url", nullable = false, columnDefinition = "TEXT")
    var url: String,

    @Column(name = "active", nullable = false)
    var active: Boolean = true,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    var id: Long? = null
        protected set
}
