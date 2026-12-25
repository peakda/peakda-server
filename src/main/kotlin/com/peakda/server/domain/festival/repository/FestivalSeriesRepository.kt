package com.peakda.server.domain.festival.repository

import com.peakda.server.domain.festival.entity.FestivalSeries
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface FestivalSeriesRepository : JpaRepository<FestivalSeries, Long> {
    fun findBySeriesKeyIn(seriesKeys: Collection<String>): List<FestivalSeries>

    @Modifying
    @Query(
        value = """
            INSERT INTO festival_series (series_key, created_at, updated_at) VALUES (:seriesKey, now(), now())
            ON CONFLICT (series_key) DO NOTHING
        """,
        nativeQuery = true,
    )
    fun insertIfAbsent(@Param("seriesKey") seriesKey: String): Int
}
