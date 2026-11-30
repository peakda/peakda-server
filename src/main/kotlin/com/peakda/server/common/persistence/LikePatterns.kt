package com.peakda.server.common.persistence

/**
 * 사용자 검색어를 LIKE 부분일치 패턴으로 바꾼다.
 *
 * 검색어의 `%`·`_`·`\` 가 와일드카드로 해석되지 않도록 [ESCAPE_CHAR] 로 이스케이프하므로,
 * 패턴을 받는 쿼리는 같은 문자를 `ESCAPE` 로 지정해야 한다 (QueryDSL `like(pattern, ESCAPE_CHAR)`, JPQL `ESCAPE '\'`).
 */
object LikePatterns {
    const val ESCAPE_CHAR = '\\'

    fun containing(keyword: String): String {
        val escaped = keyword
            .replace("$ESCAPE_CHAR", "$ESCAPE_CHAR$ESCAPE_CHAR")
            .replace("%", "$ESCAPE_CHAR%")
            .replace("_", "${ESCAPE_CHAR}_")
        return "%$escaped%"
    }
}
