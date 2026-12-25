package com.peakda.server.domain.spot.repository

import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotWinterCategory
import com.peakda.server.domain.spot.entity.WinterCategory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface SpotWinterCategoryRepository : JpaRepository<SpotWinterCategory, Long> {
    fun findBySpotId(spotId: Long): List<SpotWinterCategory>
    fun findBySpotIdIn(spotIds: Collection<Long>): List<SpotWinterCategory>

    @Query(
        """
            SELECT s FROM Spot s
            WHERE s.visible = true
              AND EXISTS (
                  SELECT 1 FROM SpotWinterCategory c
                  WHERE c.spotId = s.id AND c.category IN :categories
              )
        """,
    )
    fun findVisibleSpots(@Param("categories") categories: Collection<WinterCategory>, pageable: Pageable): Page<Spot>
}
