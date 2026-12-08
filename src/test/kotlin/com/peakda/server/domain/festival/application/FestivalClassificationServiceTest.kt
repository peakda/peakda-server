package com.peakda.server.domain.festival.application

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.entity.FestivalTheme
import com.peakda.server.domain.festival.repository.FestivalRepository
import com.peakda.server.domain.seasonal.entity.BloomCategory
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import java.time.LocalDate

class FestivalClassificationServiceTest : IntegrationTestSupport() {

    @Autowired
    lateinit var service: FestivalClassificationService

    @Autowired
    lateinit var repository: FestivalRepository

    @BeforeEach
    @AfterEach
    fun cleanUp() {
        repository.deleteAll()
    }

    @Test
    fun `기존 공공데이터 축제의 탐색 묶음을 이름으로 채우고 바뀐 행만 센다`() {
        val saved = repository.saveAllAndFlush(
            listOf(
                festival("진해 벚꽃 축제"),
                festival("서울 빛초롱"),
                festival("국제 마라톤 대회"),
                festival("태백산 눈축제", theme = FestivalTheme.SNOW),
                festival("크리스마스 트리", kind = FestivalKind.TREE, theme = FestivalTheme.TREE),
            ),
        )

        val changed = service.reclassifyFestivals()

        val byName = repository.findAllById(saved.map { requireNotNull(it.id) }).associateBy { it.name }
        assertThat(changed).isEqualTo(2)
        assertThat(byName.getValue("진해 벚꽃 축제").theme).isEqualTo(FestivalTheme.FLOWER)
        assertThat(byName.getValue("진해 벚꽃 축제").bloomCategory).isEqualTo(BloomCategory.CHERRY)
        assertThat(byName.getValue("서울 빛초롱").theme).isEqualTo(FestivalTheme.LIGHT)
        assertThat(byName.getValue("국제 마라톤 대회").theme).isNull()
        assertThat(byName.getValue("크리스마스 트리").theme).isEqualTo(FestivalTheme.TREE)
        assertThat(service.reclassifyFestivals()).isZero()
    }

    private fun festival(name: String, kind: FestivalKind = FestivalKind.FESTIVAL, theme: FestivalTheme? = null) = Festival(
        name = name,
        venue = "$name 장소",
        startDate = "2026-12-01",
        startsOn = LocalDate.of(2026, 12, 1),
        kind = kind,
        theme = theme,
    )
}
