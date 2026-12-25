package com.peakda.server.domain.cardnews.repository

import com.peakda.server.domain.cardnews.entity.CardNewsPartnerLink
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface CardNewsPartnerLinkRepository : JpaRepository<CardNewsPartnerLink, Long> {
    fun findByCardNewsIdOrderBySortOrderAsc(cardNewsId: Long): List<CardNewsPartnerLink>

    @Modifying
    @Query("DELETE FROM CardNewsPartnerLink c WHERE c.cardNewsId = :cardNewsId")
    fun deleteByCardNewsId(@Param("cardNewsId") cardNewsId: Long)
}
