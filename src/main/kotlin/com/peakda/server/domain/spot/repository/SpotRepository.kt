package com.peakda.server.domain.spot.repository

import com.peakda.server.common.persistence.LastModifiedRow
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.entity.WinterCategory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.ScrollPosition
import org.springframework.data.domain.Window
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface SpotRepository : JpaRepository<Spot, Long> {
    fun findByTypeAndAttractionId(type: SpotType, attractionId: Long): Spot?
    fun existsByIdAndVisibleTrue(id: Long): Boolean
    fun findByTypeAndKakaoPlaceId(type: SpotType, kakaoPlaceId: String): Spot?

    /** 명소 id 묶음에 대응하는 (이미 materialize 된) 명소형 Spot 들. 지도 핀에 spotId 를 채울 때 쓴다. */
    fun findByTypeAndAttractionIdIn(type: SpotType, attractionIds: Collection<Long>): List<Spot>

    /** [id] 이후 [type] Spot 의 공개 여부 동기화용 최소 컬럼을 id 오름차순으로 읽는다. 순회 중 갱신해도 누락이 없도록 keyset 으로 페이징한다. */
    fun findByTypeAndIdGreaterThanOrderByIdAsc(type: SpotType, id: Long, pageable: Pageable): List<SpotVisibilityRow>

    @Modifying
    @Query(value = "UPDATE spots SET visible = :visible, updated_at = now() WHERE id IN (:ids)", nativeQuery = true)
    fun updateVisibleByIdIn(@Param("ids") ids: Collection<Long>, @Param("visible") visible: Boolean): Int

    /** [type] 공개 Spot 의 id·수정 시각을 id 오름차순으로 (sitemap). */
    fun findByTypeAndVisibleTrueOrderByIdAsc(type: SpotType): List<LastModifiedRow>

    /** 이름 부분일치(대소문자 무시) 스팟 검색. 비공개(visible=false) 는 제외. */
    fun findByVisibleTrueAndNameContainingIgnoreCase(name: String, pageable: Pageable): Page<Spot>

    /**
     * 관리자 명소 노출 관리 — 공개 여부와 관계없이 이름 부분일치로 찾는다.
     * [namePattern] 은 서비스가 LIKE 특수문자를 이스케이프하고 앞뒤에 % 를 붙여 넘긴다. [type]·[hiddenByAdmin]·[winterCategory] 가 null 이면 조건을 두지 않는다.
     */
    @Query(
        """
            SELECT s FROM Spot s
            WHERE LOWER(s.name) LIKE LOWER(:namePattern) ESCAPE '\'
              AND (:type IS NULL OR s.type = :type)
              AND (:hiddenByAdmin IS NULL OR s.hiddenByAdmin = :hiddenByAdmin)
              AND (:winterCategory IS NULL OR EXISTS (
                  SELECT 1 FROM SpotWinterCategory c
                  WHERE c.spotId = s.id AND c.category = :winterCategory
              ))
        """,
    )
    fun searchForAdmin(
        @Param("namePattern") namePattern: String,
        @Param("type") type: SpotType?,
        @Param("hiddenByAdmin") hiddenByAdmin: Boolean?,
        @Param("winterCategory") winterCategory: WinterCategory?,
        pageable: Pageable,
    ): Page<Spot>

    fun findFirst128ByVisibleTrueAndNameContainingIgnoreCaseOrderByNameAscIdAsc(
        name: String,
        position: ScrollPosition,
    ): Window<SpotSearchCandidate>

    @Query(
        """
            SELECT s FROM Spot s
            WHERE s.visible = true
              AND s.type = :type
              AND s.latitude BETWEEN :minLat AND :maxLat
              AND s.longitude BETWEEN :minLng AND :maxLng
        """,
    )
    fun findVisibleInBoundingBox(
        @Param("type") type: SpotType,
        @Param("minLat") minLat: Double,
        @Param("maxLat") maxLat: Double,
        @Param("minLng") minLng: Double,
        @Param("maxLng") maxLng: Double,
    ): List<Spot>
}

interface SpotSearchCandidate {
    val id: Long
    val name: String
    val type: SpotType
    val attractionId: Long?
}

/** Spot 공개 여부 동기화에 필요한 컬럼만 읽는 projection. */
interface SpotVisibilityRow {
    val id: Long
    val attractionId: Long?
    val visible: Boolean
    val hiddenByAdmin: Boolean
}
