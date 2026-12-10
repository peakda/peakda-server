package com.peakda.server.domain.cardnews.entity

import com.peakda.server.common.persistence.BaseTimeEntity
import com.peakda.server.domain.collection.entity.CollectionSeason
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate

@Entity
@Table(name = "card_news")
class CardNews(
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, columnDefinition = "TEXT")
    var type: CardNewsType,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, columnDefinition = "TEXT")
    var status: CardNewsStatus,

    @Column(name = "title", nullable = false, columnDefinition = "TEXT")
    var title: String,

    @Column(name = "caption", nullable = false, columnDefinition = "TEXT")
    var caption: String,

    @Column(name = "cover_image_key", nullable = false, columnDefinition = "TEXT")
    var coverImageKey: String,

    @Column(name = "source_url", columnDefinition = "TEXT")
    var sourceUrl: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "season", nullable = false, columnDefinition = "TEXT")
    var season: CollectionSeason,

    @Column(name = "exposure_starts_on", nullable = false)
    var exposureStartsOn: LocalDate,

    @Column(name = "exposure_ends_on", nullable = false)
    var exposureEndsOn: LocalDate,

    @Column(name = "representative", nullable = false)
    var representative: Boolean = false,

    @Column(name = "keep_in_archive", nullable = false)
    var keepInArchive: Boolean = false,

    @Column(name = "published_at")
    var publishedAt: Instant? = null,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    var id: Long? = null
        protected set
}
