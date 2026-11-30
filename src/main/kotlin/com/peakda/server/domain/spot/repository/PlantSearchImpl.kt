package com.peakda.server.domain.spot.repository

import com.peakda.server.domain.spot.entity.Plant
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.entity.QPlant
import com.querydsl.jpa.impl.JPAQueryFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.support.PageableUtils
import org.springframework.data.support.PageableExecutionUtils

class PlantSearchImpl(
    private val queryFactory: JPAQueryFactory,
) : PlantSearch {
    override fun findAdminPlants(status: PlantStatus?, suggestedOnly: Boolean, pageable: Pageable): Page<Plant> {
        val plant = QPlant.plant
        val filters = listOfNotNull(
            status?.let { plant.status.eq(it) },
            if (suggestedOnly) plant.suggestedByUserId.isNotNull else null,
        ).toTypedArray()

        val query = queryFactory.selectFrom(plant).where(*filters).orderBy(plant.id.desc())
        if (pageable.isPaged) {
            query.offset(PageableUtils.getOffsetAsInteger(pageable).toLong()).limit(pageable.pageSize.toLong())
        }

        return PageableExecutionUtils.getPage(query.fetch(), pageable) {
            queryFactory.select(plant.id.count()).from(plant).where(*filters).fetchOne() ?: 0L
        }
    }
}
