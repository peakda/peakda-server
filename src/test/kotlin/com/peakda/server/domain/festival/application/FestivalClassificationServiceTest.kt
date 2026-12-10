package com.peakda.server.domain.festival.application

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.festival.entity.FestivalTheme
import com.peakda.server.domain.festival.repository.FestivalRepository
import com.peakda.server.domain.festival.repository.FestivalSeriesRepository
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

    @Autowired
    lateinit var seriesRepository: FestivalSeriesRepository

    @BeforeEach
    @AfterEach
    fun cleanUp() {
        repository.deleteAll()
        seriesRepository.deleteAll()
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
        assertThat(changed).isEqualTo(5)
        assertThat(byName.getValue("진해 벚꽃 축제").theme).isEqualTo(FestivalTheme.FLOWER)
        assertThat(byName.getValue("진해 벚꽃 축제").bloomCategory).isEqualTo(BloomCategory.CHERRY)
        assertThat(byName.getValue("서울 빛초롱").theme).isEqualTo(FestivalTheme.LIGHT)
        assertThat(byName.getValue("국제 마라톤 대회").theme).isNull()
        assertThat(byName.getValue("크리스마스 트리").theme).isEqualTo(FestivalTheme.TREE)
        assertThat(service.reclassifyFestivals()).isZero()
    }

    @Test
    fun `회차와 연도를 뺀 이름과 시도가 같으면 같은 회차 묶음으로 채우고 이미 있는 묶음은 바꾸지 않는다`() {
        val saved = repository.saveAllAndFlush(
            listOf(
                festival("제25회 진해군항제", startsOn = LocalDate.of(2025, 3, 28), roadAddress = "경상남도 창원시 진해구"),
                festival("제26회 진해군항제", startsOn = LocalDate.of(2026, 3, 27), roadAddress = "경남 창원시 진해구"),
                festival("2026 진해군항제", startsOn = LocalDate.of(2026, 12, 1), roadAddress = "전라남도 여수시"),
            ),
        )

        service.reclassifyFestivals()
        val byStart = repository.findAllById(saved.map { requireNotNull(it.id) }).associateBy { it.startsOn }
        val jinhae2025 = byStart.getValue(LocalDate.of(2025, 3, 28)).seriesId
        val jinhae2026 = byStart.getValue(LocalDate.of(2026, 3, 27)).seriesId
        val yeosu = byStart.getValue(LocalDate.of(2026, 12, 1)).seriesId

        assertThat(jinhae2025).isNotNull().isEqualTo(jinhae2026)
        assertThat(yeosu).isNotNull().isNotEqualTo(jinhae2025)
        assertThat(service.reclassifyFestivals()).isZero()
    }

    private fun festival(
        name: String,
        kind: FestivalKind = FestivalKind.FESTIVAL,
        theme: FestivalTheme? = null,
        startsOn: LocalDate = LocalDate.of(2026, 12, 1),
        roadAddress: String? = null,
    ) = Festival(
        name = name,
        venue = "$name 장소",
        startDate = startsOn.toString(),
        startsOn = startsOn,
        roadAddress = roadAddress,
        kind = kind,
        theme = theme,
    )
}
