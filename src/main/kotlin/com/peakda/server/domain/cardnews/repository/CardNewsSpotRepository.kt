package com.peakda.server.domain.cardnews.repository

import com.peakda.server.domain.cardnews.entity.CardNewsSpot
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface CardNewsSpotRepository : JpaRepository<CardNewsSpot, Long> {
    fun findByCardNewsIdOrderByChipOrderAsc(cardNewsId: Long): List<CardNewsSpot>

    fun findByCardNewsIdInOrderByCardNewsIdAscChipOrderAsc(cardNewsIds: Collection<Long>): List<CardNewsSpot>

    // 파생 delete 는 같은 flush 의 insert 보다 늦게 나가 유니크 제약을 어기므로 벌크 JPQL 로 지운다.
    @Modifying
    @Query("DELETE FROM CardNewsSpot c WHERE c.cardNewsId = :cardNewsId")
    fun deleteByCardNewsId(@Param("cardNewsId") cardNewsId: Long)
}
