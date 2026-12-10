package com.peakda.server.domain.festival.application

import com.peakda.server.domain.festival.repository.FestivalSeriesRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional

@Service
class FestivalSeriesAssigner(
    private val festivalSeriesRepository: FestivalSeriesRepository,
) {
    @Transactional(propagation = Propagation.MANDATORY)
    fun idsFor(seriesKeys: Collection<String>): Map<String, Long> {
        if (seriesKeys.isEmpty()) return emptyMap()
        val existing = festivalSeriesRepository.findBySeriesKeyIn(seriesKeys).associate { it.seriesKey to requireNotNull(it.id) }
        val missing = seriesKeys.filterNot(existing::containsKey).distinct()
        if (missing.isEmpty()) return existing
        missing.sorted().forEach(festivalSeriesRepository::insertIfAbsent)
        return existing + festivalSeriesRepository.findBySeriesKeyIn(missing).associate { it.seriesKey to requireNotNull(it.id) }
    }
}
