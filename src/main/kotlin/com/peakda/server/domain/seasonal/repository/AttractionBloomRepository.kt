package com.peakda.server.domain.seasonal.repository

import com.peakda.server.domain.seasonal.entity.AttractionBloom
import com.peakda.server.domain.seasonal.entity.BloomCategory
import com.peakda.server.domain.seasonal.entity.TagSource
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Slice
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

private const val ATTRACTION_BLOOM_UPSERT_SQL = """
    INSERT INTO attraction_blooms (
        attraction_id, bloom_category, source, confidence, evidence, created_at, updated_at
    ) VALUES (
        :#{#command.attractionId}, :#{#command.bloomCategory}, :#{#command.source},
        :#{#command.confidence}, :#{#command.evidence}, now(), now()
    )
    ON CONFLICT ON CONSTRAINT uk_attraction_blooms_attraction_category_source DO UPDATE SET
        confidence = EXCLUDED.confidence,
        evidence = EXCLUDED.evidence,
        updated_at = now()
"""

interface AttractionBloomRepository : JpaRepository<AttractionBloom, Long> {

    fun findByAttractionId(attractionId: Long): List<AttractionBloom>

    fun existsByAttractionId(attractionId: Long): Boolean

    fun findByBloomCategory(bloomCategory: BloomCategory): List<AttractionBloom>

    /** 카테고리에 태깅된 명소 id 를 출처 중복 없이(distinct) 페이지 단위로 조회. 추정 배치의 순회 단위. */
    @Query("SELECT DISTINCT ab.attractionId FROM AttractionBloom ab WHERE ab.bloomCategory = :category")
    fun findDistinctAttractionIdsByBloomCategory(
        @Param("category") category: BloomCategory,
        pageable: Pageable,
    ): Page<Long>

    /** 개화 태그가 하나라도 있는 명소 id. 예보 구역 매핑처럼 계절 명소 전체를 훑는 배치가 페이지 단위로 읽는다. */
    @Query("SELECT DISTINCT ab.attractionId FROM AttractionBloom ab ORDER BY ab.attractionId")
    fun findDistinctAttractionIds(pageable: Pageable): Slice<Long>

    @Modifying
    @Query(value = ATTRACTION_BLOOM_UPSERT_SQL, nativeQuery = true)
    fun upsert(@Param("command") command: AttractionBloomUpsertCommand): Int

    /** 주어진 출처 중 [before] 이전에 마지막으로 갱신된 태그를 삭제한다. */
    @Modifying
    @Query("DELETE FROM AttractionBloom ab WHERE ab.source IN :sources AND ab.updatedAt < :before")
    fun deleteBySourceInAndUpdatedAtBefore(
        @Param("sources") sources: Collection<TagSource>,
        @Param("before") before: Instant,
    ): Int
}

/**
 * [AttractionBloom] upsert 입력. enum 은 native 바인딩 모호성을 피하려 `name` 문자열로 전달한다.
 */
data class AttractionBloomUpsertCommand(
    val attractionId: Long,
    val bloomCategory: String,
    val source: String,
    val confidence: Double,
    val evidence: String?,
)
