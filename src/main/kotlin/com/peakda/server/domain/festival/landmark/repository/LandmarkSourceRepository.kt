package com.peakda.server.domain.festival.landmark.repository

import com.peakda.server.domain.festival.landmark.entity.LandmarkSource
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface LandmarkSourceRepository : JpaRepository<LandmarkSource, Long> {
    fun findByFestivalIdOrderBySortOrderAsc(festivalId: Long): List<LandmarkSource>

    fun countByFestivalId(festivalId: Long): Long

    // 파생 delete 는 같은 flush 의 insert 보다 늦게 나가 순서 유니크 제약을 어기므로 벌크 JPQL 로 지운다.
    @Modifying
    @Query("DELETE FROM LandmarkSource s WHERE s.festivalId = :festivalId")
    fun deleteByFestivalId(@Param("festivalId") festivalId: Long)
}
