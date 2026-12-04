package com.peakda.server.domain.collection.entity

import com.peakda.server.common.test.IntegrationTestSupport
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/** 시드 식물이 개화 카테고리 또는 같은 이름으로 도감 항목에 연결되는지 실제 마이그레이션 결과로 확인한다. */
class PlantCollectionFlowerMigrationTest : IntegrationTestSupport() {

    @Autowired lateinit var jdbc: JdbcTemplate

    @Test
    fun `시드 식물 13종은 같은 이름의 도감 항목으로 연결된다`() {
        val mapped = jdbc.queryForList(
            "select name, collection_flower from plants where name in (${SEEDED.keys.joinToString { "'$it'" }})",
        ).associate { it["name"] as String to it["collection_flower"] as String? }

        assertThat(mapped).isEqualTo(SEEDED)
    }

    @Test
    fun `해바라기 식물이 승인 상태로 개화 카테고리·도감 항목·여름 계절과 함께 있다`() {
        val row = jdbc.queryForMap(
            "select id, status, bloom_category, collection_flower from plants where name = '해바라기'",
        )
        val seasons = jdbc.queryForList(
            "select season from plant_seasons where plant_id = ?", String::class.java, row["id"],
        )

        assertThat(row["status"]).isEqualTo("ACTIVE")
        assertThat(row["bloom_category"]).isEqualTo("SUNFLOWER")
        assertThat(row["collection_flower"]).isEqualTo("SUNFLOWER")
        assertThat(seasons).containsExactly("SUMMER")
    }

    @Test
    fun `도감 enum 과 DB 제약은 같은 19종이다`() {
        val definition = jdbc.queryForObject(
            "select pg_get_constraintdef(oid) from pg_constraint where conname = 'ck_plants_collection_flower'",
            String::class.java,
        )!!
        val allowed = Regex("'([A-Z_]+)'").findAll(definition).map { it.groupValues[1] }.toSet()

        assertThat(allowed).isEqualTo(CollectionFlower.entries.map { it.name }.toSet())
    }

    private companion object {
        val SEEDED = mapOf(
            "동백꽃" to "CAMELLIA", "매화" to "PLUM", "개나리" to "FORSYTHIA", "벚꽃" to "CHERRY",
            "철쭉" to "AZALEA", "진달래" to "AZALEA_KR", "유채꽃" to "CANOLA", "수국" to "HYDRANGEA",
            "연꽃" to "LOTUS", "코스모스" to "COSMOS", "단풍" to "MAPLE", "핑크뮬리" to "PINK_MUHLY",
            "억새" to "SILVERGRASS",
        )
    }
}
