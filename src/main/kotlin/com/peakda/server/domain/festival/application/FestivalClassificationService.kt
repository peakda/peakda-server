package com.peakda.server.domain.festival.application

import com.peakda.server.domain.festival.repository.FestivalRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

@Service
class FestivalClassificationService(
    private val festivalRepository: FestivalRepository,
    private val seriesAssigner: FestivalSeriesAssigner,
    transactionManager: PlatformTransactionManager,
) {
    private val transactionTemplate = TransactionTemplate(transactionManager)

    fun reclassifyFestivals(): Int {
        var cursor = 0L
        var changed = 0
        while (true) {
            val page = transactionTemplate.execute {
                val festivals = festivalRepository.findTop500ByIdGreaterThanOrderByIdAsc(cursor)
                val seriesKeys = festivals.filter { it.seriesId == null }
                    .associateWith { FestivalSeriesKey.of(it.name, it.roadAddress, it.landLotAddress) }
                val seriesIds = seriesAssigner.idsFor(seriesKeys.values.filterNotNull().toSet())
                festivals.forEach { festival ->
                    val classification = FestivalClassification.of(festival.kind, festival.name)
                    val seriesId = festival.seriesId ?: seriesKeys[festival]?.let(seriesIds::get)
                    if (festival.theme != classification.theme ||
                        festival.bloomCategory != classification.bloomCategory ||
                        festival.seriesId != seriesId
                    ) {
                        festival.theme = classification.theme
                        festival.bloomCategory = classification.bloomCategory
                        festival.seriesId = seriesId
                        changed++
                    }
                }
                festivals.mapNotNull { it.id }
            }.orEmpty()
            if (page.isEmpty()) return changed
            cursor = page.last()
        }
    }
}
