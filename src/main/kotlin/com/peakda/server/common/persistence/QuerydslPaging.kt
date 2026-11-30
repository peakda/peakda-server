package com.peakda.server.common.persistence

import com.querydsl.jpa.impl.JPAQuery
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.support.PageableUtils
import org.springframework.data.support.PageableExecutionUtils

/**
 * QueryDSL 조회를 Spring Data 파생 쿼리와 같은 규칙으로 페이지 실행한다.
 *
 * - unpaged 면 offset·limit 없이 전체를 조회한다.
 * - offset 이 `Integer.MAX_VALUE` 를 넘으면 JPA 가 받을 수 없으므로 거부한다.
 * - 첫 페이지가 다 차지 않았거나 마지막 페이지라 전체 건수를 알 수 있으면 [count] 를 실행하지 않는다.
 *
 * 정렬과 조건은 호출측이 query 에 직접 건다. [count] 는 content 와 같은 조건으로 전체 건수를 센다.
 */
fun <T> JPAQuery<T>.fetchPage(pageable: Pageable, count: () -> Long): Page<T> {
    if (pageable.isPaged) {
        offset(PageableUtils.getOffsetAsInteger(pageable).toLong()).limit(pageable.pageSize.toLong())
    }
    return PageableExecutionUtils.getPage(fetch(), pageable, count)
}
