package com.peakda.server.domain.festival.repository

import com.peakda.server.common.persistence.LikePatterns
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.entity.QFestival
import com.querydsl.core.types.dsl.Expressions
import com.querydsl.jpa.impl.JPAQueryFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.support.PageableUtils
import org.springframework.data.support.PageableExecutionUtils

class FestivalSearchImpl(
    private val queryFactory: JPAQueryFactory,
) : FestivalSearch {
    override fun findAdminFestivals(nameKeyword: String?, kind: FestivalKind?, pageable: Pageable): Page<Festival> {
        val festival = QFestival.festival
        val filters = listOfNotNull(
            nameKeyword?.let {
                festival.name.upper()
                    .like(Expressions.asString(LikePatterns.containing(it)).upper(), LikePatterns.ESCAPE_CHAR)
            },
            kind?.let { festival.kind.eq(it) },
        ).toTypedArray()

        val query = queryFactory.selectFrom(festival).where(*filters).orderBy(festival.id.desc())
        if (pageable.isPaged) {
            query.offset(PageableUtils.getOffsetAsInteger(pageable).toLong()).limit(pageable.pageSize.toLong())
        }

        return PageableExecutionUtils.getPage(query.fetch(), pageable) {
            queryFactory.select(festival.id.count()).from(festival).where(*filters).fetchOne() ?: 0L
        }
    }
}
