package com.peakda.server.domain.festival.entity

/**
 * 축제 종류. [TREE]와 [SUNRISE]는 운영 기간으로 단계를 나누는 명소로, 관리자가 직접 등록한다.
 *
 * 축제 상세·주변 축제·sitemap 공개 조회는 모든 종류를 노출하고 응답의 `kind`로 구분한다. 명소([LANDMARKS])는 관리자가 공개한 것만 노출한다.
 * 탐색 화면의 축제 목록은 종류와 이름으로 정한 [FestivalTheme]으로 고른다. 꽃 태깅·개화 추정, 방문 추천 이유(축제 진행 중)는 [FESTIVAL]만 대상으로 한다.
 */
enum class FestivalKind {
    FESTIVAL,
    TREE,
    SUNRISE,
    ;

    companion object {
        val LANDMARKS: List<FestivalKind> = listOf(TREE, SUNRISE)

        // 일출 명소는 기간 없이 1년 내내 보여 준다.
        val OPEN_ENDED: List<FestivalKind> = listOf(SUNRISE)

        // 트리는 종료일이 비어 있으면 종료 미정이다. 축제는 종료일이 없으면 하루 행사로 본다.
        val UNDECIDED_END: List<FestivalKind> = listOf(TREE)
    }
}
