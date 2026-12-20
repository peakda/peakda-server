package com.peakda.server.domain.festival.landmark.repository

import com.peakda.server.common.persistence.LikePatterns
import com.peakda.server.common.persistence.fetchPage
import com.peakda.server.domain.festival.entity.FestivalEditorialStatus
import com.peakda.server.domain.festival.entity.QFestival
import com.peakda.server.domain.festival.entity.QFestivalEditorial
import com.peakda.server.domain.festival.landmark.entity.QFestivalLandmark
import com.querydsl.core.types.dsl.BooleanExpression
import com.querydsl.core.types.dsl.Expressions
import com.querydsl.jpa.impl.JPAQuery
import com.querydsl.jpa.impl.JPAQueryFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

class FestivalLandmarkSearchImpl(
    private val queryFactory: JPAQueryFactory,
) : FestivalLandmarkSearch {
    private val festival = QFestival.festival
    private val landmark = QFestivalLandmark.festivalLandmark
    private val editorial = QFestivalEditorial.festivalEditorial

    override fun findAdminLandmarks(condition: LandmarkAdminSearchCondition, pageable: Pageable): Page<LandmarkAdminRow> =
        joined(queryFactory.select(festival, landmark, editorial.status).from(festival))
            .where(*filters(condition))
            .orderBy(festival.id.desc())
            .fetchPage(pageable) { countAdminLandmarks(condition) }
            .map { tuple ->
                LandmarkAdminRow(
                    festival = requireNotNull(tuple.get(festival)),
                    landmark = tuple.get(landmark),
                    editorialStatus = tuple.get(editorial.status),
                )
            }

    override fun countAdminLandmarks(condition: LandmarkAdminSearchCondition): Long =
        joined(queryFactory.select(festival.id.count()).from(festival))
            .where(*filters(condition))
            .fetchOne() ?: 0L

    private fun <T> joined(query: JPAQuery<T>): JPAQuery<T> = query
        .leftJoin(landmark).on(landmark.festivalId.eq(festival.id))
        .leftJoin(editorial).on(editorial.festivalId.eq(festival.id))

    private fun filters(condition: LandmarkAdminSearchCondition): Array<BooleanExpression> = listOfNotNull(
        festival.kind.`in`(condition.kinds),
        condition.nameKeyword?.let {
            festival.name.upper()
                .like(Expressions.asString(LikePatterns.containing(it)).upper(), LikePatterns.ESCAPE_CHAR)
        },
        condition.status?.let(::statusIs),
        condition.recheck?.let(::needsRecheck),
        condition.ending?.let(::endsWithin),
    ).toTypedArray()

    private fun statusIs(status: FestivalEditorialStatus): BooleanExpression =
        if (status == FestivalEditorialStatus.DRAFT) {
            editorial.status.isNull.or(editorial.status.eq(status))
        } else {
            editorial.status.eq(status)
        }

    private fun needsRecheck(recheck: LandmarkAdminSearchCondition.Recheck): BooleanExpression {
        val stale = landmark.lastVerifiedOn.isNull.or(landmark.lastVerifiedOn.lt(recheck.verifiedBefore))
        val uncertainEnd = landmark.endDateStatus.`in`(recheck.uncertainEndDateStatuses)
        val notEnded = landmark.endDateStatus.isNull
            .or(landmark.endDateStatus.ne(recheck.confirmedEndDateStatus))
            .or(festival.endsOn.isNull)
            .or(festival.endsOn.goe(recheck.activeOn))
        return stale.or(uncertainEnd).and(notEnded)
    }

    private fun endsWithin(ending: LandmarkAdminSearchCondition.Ending): BooleanExpression =
        landmark.endDateStatus.eq(ending.endDateStatus)
            .and(festival.endsOn.between(ending.from, ending.to))
}
