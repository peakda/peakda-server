package com.peakda.server.domain.festival.landmark.repository

import com.peakda.server.domain.festival.landmark.entity.LandmarkDateRule
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDate

interface LandmarkDateRuleRepository : JpaRepository<LandmarkDateRule, Long> {
    fun findByFestivalIdOrderBySortOrderAsc(festivalId: Long): List<LandmarkDateRule>

    fun findByFestivalIdAndEndsOnGreaterThanEqualOrderByStartsOnAscSortOrderAsc(
        festivalId: Long,
        from: LocalDate,
    ): List<LandmarkDateRule>

    fun findByFestivalIdAndStartsOnLessThanEqualAndEndsOnGreaterThanEqualOrderBySortOrderAsc(
        festivalId: Long,
        startsOnOrBefore: LocalDate,
        endsOnOrAfter: LocalDate,
    ): List<LandmarkDateRule>

    // 파생 delete 는 같은 flush 의 insert 보다 늦게 나가 순서 유니크 제약을 어기므로 벌크 JPQL 로 지운다.
    @Modifying
    @Query("DELETE FROM LandmarkDateRule r WHERE r.festivalId = :festivalId")
    fun deleteByFestivalId(@Param("festivalId") festivalId: Long)
}
