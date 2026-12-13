package com.peakda.server.domain.cardnews.repository

import com.peakda.server.domain.cardnews.entity.CardNews
import com.peakda.server.domain.cardnews.entity.CardNewsStatus
import com.peakda.server.domain.cardnews.entity.CardNewsType
import com.peakda.server.domain.collection.entity.CollectionSeason
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Slice
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDate

interface CardNewsRepository : JpaRepository<CardNews, Long> {

    @Query(
        """
            SELECT c FROM CardNews c
            WHERE (:status IS NULL OR c.status = :status)
              AND (:type IS NULL OR c.type = :type)
            ORDER BY c.id DESC
        """,
    )
    fun findForAdmin(
        @Param("status") status: CardNewsStatus?,
        @Param("type") type: CardNewsType?,
        pageable: Pageable,
    ): Page<CardNews>

    @Query(
        """
            SELECT c FROM CardNews c
            WHERE c.status = :status
              AND c.type = :type
              AND (:representative IS NULL OR c.representative = :representative)
              AND c.exposureStartsOn <= :date
              AND c.exposureEndsOn >= :date
            ORDER BY c.publishedAt DESC, c.id DESC
        """,
    )
    fun findExposedOn(
        @Param("status") status: CardNewsStatus,
        @Param("type") type: CardNewsType,
        @Param("representative") representative: Boolean?,
        @Param("date") date: LocalDate,
        pageable: Pageable,
    ): List<CardNews>

    @Query(
        """
            SELECT c FROM CardNews c
            WHERE c.status = :status
              AND c.type = :type
              AND c.season = :season
              AND c.keepInArchive = true
              AND c.exposureEndsOn < :date
            ORDER BY c.publishedAt DESC, c.id DESC
        """,
    )
    fun findArchivedEndedBefore(
        @Param("status") status: CardNewsStatus,
        @Param("type") type: CardNewsType,
        @Param("season") season: CollectionSeason,
        @Param("date") date: LocalDate,
        pageable: Pageable,
    ): List<CardNews>

    @Query(
        """
            SELECT c FROM CardNews c
            WHERE c.status = :status
              AND (:type IS NULL OR c.type = :type)
              AND c.exposureStartsOn <= :date
              AND (c.exposureEndsOn >= :date OR c.keepInArchive = true)
            ORDER BY c.publishedAt DESC, c.id DESC
        """,
    )
    fun findExposedOrArchived(
        @Param("status") status: CardNewsStatus,
        @Param("type") type: CardNewsType?,
        @Param("date") date: LocalDate,
        pageable: Pageable,
    ): Page<CardNews>

    @Query(
        """
            SELECT c FROM CardNews c
            WHERE c.status = :status
              AND c.type = :type
              AND c.exposureStartsOn <= :date
            ORDER BY c.publishedAt DESC, c.id DESC
        """,
    )
    fun findStartedOn(
        @Param("status") status: CardNewsStatus,
        @Param("type") type: CardNewsType,
        @Param("date") date: LocalDate,
        pageable: Pageable,
    ): Slice<CardNews>
}
