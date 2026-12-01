package com.peakda.server.domain.spot.repository

import com.peakda.server.common.persistence.fetchPage
import com.peakda.server.domain.spot.entity.Plant
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.entity.QPlant
import com.querydsl.jpa.impl.JPAQueryFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

class PlantSearchImpl(
    private val queryFactory: JPAQueryFactory,
) : PlantSearch {
    override fun findAdminPlants(status: PlantStatus?, suggestedOnly: Boolean, pageable: Pageable): Page<Plant> {
        val plant = QPlant.plant
        val filters = listOfNotNull(
            status?.let { plant.status.eq(it) },
            if (suggestedOnly) plant.suggestedByUserId.isNotNull else null,
        ).toTypedArray()

        return queryFactory.selectFrom(plant).where(*filters).orderBy(plant.id.desc())
            .fetchPage(pageable) {
                queryFactory.select(plant.id.count()).from(plant).where(*filters).fetchOne() ?: 0L
            }
    }
}
