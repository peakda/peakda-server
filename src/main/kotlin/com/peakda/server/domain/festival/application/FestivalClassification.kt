package com.peakda.server.domain.festival.application

import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.entity.FestivalTheme
import com.peakda.server.domain.seasonal.entity.BloomCategory

data class FestivalClassification(
    val theme: FestivalTheme?,
    val bloomCategory: BloomCategory?,
) {
    companion object {
        // 꽃 이름과 함께 있으면 꽃 축제로 본다. 빛·눈·얼음끼리는 이 순서로 먼저 맞는 쪽이다.
        private val keywordThemes = listOf(
            FestivalTheme.LIGHT to listOf("빛", "일루미네이션"),
            FestivalTheme.SNOW to listOf("눈"),
            FestivalTheme.ICE to listOf("얼음", "빙어"),
        )

        fun of(kind: FestivalKind, name: String): FestivalClassification = when (kind) {
            FestivalKind.TREE -> FestivalClassification(FestivalTheme.TREE, null)
            FestivalKind.SUNRISE -> FestivalClassification(FestivalTheme.SUNRISE, null)
            FestivalKind.FESTIVAL -> {
                val flower = BloomCategory.ofFestivalName(name)
                when {
                    flower != null -> FestivalClassification(FestivalTheme.FLOWER, flower)
                    else -> FestivalClassification(
                        keywordThemes.firstOrNull { (_, keywords) -> keywords.any(name::contains) }?.first,
                        null,
                    )
                }
            }
        }
    }
}
