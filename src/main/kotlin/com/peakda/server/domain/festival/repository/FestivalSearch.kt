package com.peakda.server.domain.festival.repository

import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalKind
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

interface FestivalSearch {
    /**
     * 백오피스 축제 목록. 값이 있는 조건만 AND 로 결합한다.
     *
     * [nameKeyword] 는 대소문자를 무시한 이름 부분일치이며 `%`·`_`·`\` 도 글자 그대로 찾는다. null 이면 이름 조건을 걸지 않는다.
     * 정렬은 항상 id 내림차순이다. 고유한 id 가 첫 정렬 키라 [pageable] 의 Sort 는 결과에 영향이 없어 적용하지 않는다.
     */
    fun findAdminFestivals(nameKeyword: String?, kind: FestivalKind?, pageable: Pageable): Page<Festival>
}
