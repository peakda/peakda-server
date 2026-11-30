package com.peakda.server.common.persistence

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class LikePatternsTest {

    @Test
    fun `검색어를 부분일치 패턴으로 감싼다`() {
        assertThat(LikePatterns.containing("벚꽃")).isEqualTo("%벚꽃%")
    }

    @Test
    fun `와일드카드와 이스케이프 문자를 글자 그대로 비교하도록 이스케이프한다`() {
        assertThat(LikePatterns.containing("""a%b_c\d""")).isEqualTo("""%a\%b\_c\\d%""")
    }

    @Test
    fun `이미 이스케이프된 것처럼 보이는 입력도 한 번 더 이스케이프한다`() {
        assertThat(LikePatterns.containing("""\%""")).isEqualTo("""%\\\%%""")
    }
}
