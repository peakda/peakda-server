package com.peakda.server.domain.festival.application

import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.repository.FestivalRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

@Service
class FestivalClassificationService(
    private val festivalRepository: FestivalRepository,
    transactionManager: PlatformTransactionManager,
) {
    private val transactionTemplate = TransactionTemplate(transactionManager)

    fun reclassifyFestivals(): Int {
        var cursor = 0L
        var changed = 0
        while (true) {
            val page = transactionTemplate.execute {
                val festivals = festivalRepository.findTop500ByKindAndIdGreaterThanOrderByIdAsc(FestivalKind.FESTIVAL, cursor)
                festivals.forEach { festival ->
                    val classification = FestivalClassification.of(festival.kind, festival.name)
                    if (festival.theme != classification.theme || festival.bloomCategory != classification.bloomCategory) {
                        festival.theme = classification.theme
                        festival.bloomCategory = classification.bloomCategory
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
