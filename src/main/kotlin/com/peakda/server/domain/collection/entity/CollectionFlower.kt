package com.peakda.server.domain.collection.entity

import com.peakda.server.domain.seasonal.entity.BloomCategory
import com.peakda.server.domain.seasonal.entity.MonthDayRange

/**
 * 계절 도감(SCR-024)과 피드 꽃 필터(SCR-023c)가 함께 쓰는 꽃 19종. 선언 순서가 화면의 계절 순 고정 순서다.
 *
 * 기록에는 식물(`plants`)이 태깅되므로 식물마다 이 항목을 지정해 연결한다(`plants.collection_flower`).
 * 개화 추정에 쓰는 [BloomCategory]와 겹치는 꽃은 [bloomCategory]로 평년 절정 기간을 가져온다.
 * 튤립·메밀꽃·은행나무·트리 명소는 평년 기간 데이터가 없어 [typicalPeakRange]가 null이다.
 */
enum class CollectionFlower(
    val displayName: String,
    val season: CollectionSeason,
    val bloomCategory: BloomCategory?,
) {
    PLUM("매화", CollectionSeason.SPRING, BloomCategory.PLUM),
    CHERRY("벚꽃", CollectionSeason.SPRING, BloomCategory.CHERRY),
    FORSYTHIA("개나리", CollectionSeason.SPRING, BloomCategory.FORSYTHIA),
    AZALEA_KR("진달래", CollectionSeason.SPRING, BloomCategory.AZALEA_KR),
    AZALEA("철쭉", CollectionSeason.SPRING, BloomCategory.AZALEA),
    CANOLA("유채꽃", CollectionSeason.SPRING, BloomCategory.CANOLA),
    TULIP("튤립", CollectionSeason.SPRING, null),
    HYDRANGEA("수국", CollectionSeason.SUMMER, BloomCategory.HYDRANGEA),
    LOTUS("연꽃", CollectionSeason.SUMMER, BloomCategory.LOTUS),
    SUNFLOWER("해바라기", CollectionSeason.SUMMER, BloomCategory.SUNFLOWER),
    BUCKWHEAT("메밀꽃", CollectionSeason.AUTUMN, null),
    COSMOS("코스모스", CollectionSeason.AUTUMN, BloomCategory.COSMOS),
    PINK_MUHLY("핑크뮬리", CollectionSeason.AUTUMN, BloomCategory.PINK_MUHLY),
    SILVERGRASS("억새", CollectionSeason.AUTUMN, BloomCategory.SILVERGRASS),
    CHRYSANTHEMUM("국화", CollectionSeason.AUTUMN, BloomCategory.CHRYSANTHEMUM),
    MAPLE("단풍", CollectionSeason.AUTUMN, BloomCategory.MAPLE),
    GINKGO("은행나무", CollectionSeason.AUTUMN, null),
    CAMELLIA("동백꽃", CollectionSeason.WINTER, BloomCategory.CAMELLIA),
    CHRISTMAS_TREE("트리 명소", CollectionSeason.WINTER, null),
    ;

    /** 평년 절정 기간. 피드의 "이번 시즌" 판단과 "보통 ○월에 절정" 문구에 쓴다. */
    val typicalPeakRange: MonthDayRange?
        get() = bloomCategory?.typicalPeakRange
}
