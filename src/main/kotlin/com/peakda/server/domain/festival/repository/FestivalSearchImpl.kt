package com.peakda.server.domain.festival.repository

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
                festival.name.upper().like(Expressions.asString(containsPattern(it)).upper(), LIKE_ESCAPE)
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

    /** Spring Data 의 `ContainingIgnoreCase` 와 같이 와일드카드를 이스케이프해 부분일치 패턴을 만든다. */
    private fun containsPattern(keyword: String): String {
        val escaped = keyword
            .replace("""\""", """\\""")
            .replace("%", """\%""")
            .replace("_", """\_""")
        return "%$escaped%"
    }

    private companion object {
        const val LIKE_ESCAPE = '\\'
    }
}
