package com.peakda.server.domain.festival.repository

import com.peakda.server.common.persistence.LastModifiedRow
import com.peakda.server.domain.festival.entity.Festival
import com.peakda.server.domain.festival.entity.FestivalKind
import com.peakda.server.domain.seasonal.entity.BloomCategory
import jakarta.persistence.LockModeType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDate

private const val FESTIVAL_UPSERT_SQL = """
    INSERT INTO festivals (
        name, venue, start_date, end_date, starts_on, ends_on, host_organization, organizing_institution,
        supporting_institution, phone_number, homepage_url, road_address, land_lot_address,
        latitude, longitude, reference_date, provider_institution_code, provider_institution_name,
        theme, bloom_category, series_id, created_at, updated_at
    ) VALUES (
        :#{#command.name}, :#{#command.venue}, :#{#command.startDate}, :#{#command.endDate},
        :#{#command.startsOn}, :#{#command.endsOn},
        :#{#command.hostOrganization}, :#{#command.organizingInstitution}, :#{#command.supportingInstitution},
        :#{#command.phoneNumber}, :#{#command.homepageUrl}, :#{#command.roadAddress},
        :#{#command.landLotAddress}, :#{#command.latitude}, :#{#command.longitude},
        :#{#command.referenceDate}, :#{#command.providerInstitutionCode},
        :#{#command.providerInstitutionName}, :#{#command.theme}, :#{#command.bloomCategory},
        :#{#command.seriesId}, now(), now()
    )
    ON CONFLICT ON CONSTRAINT uk_festivals_name_venue_start DO UPDATE SET
        end_date = COALESCE(EXCLUDED.end_date, festivals.end_date),
        starts_on = COALESCE(EXCLUDED.starts_on, festivals.starts_on),
        ends_on = COALESCE(EXCLUDED.ends_on, festivals.ends_on),
        host_organization = COALESCE(EXCLUDED.host_organization, festivals.host_organization),
        organizing_institution = COALESCE(EXCLUDED.organizing_institution, festivals.organizing_institution),
        supporting_institution = COALESCE(EXCLUDED.supporting_institution, festivals.supporting_institution),
        phone_number = COALESCE(EXCLUDED.phone_number, festivals.phone_number),
        homepage_url = COALESCE(EXCLUDED.homepage_url, festivals.homepage_url),
        road_address = COALESCE(EXCLUDED.road_address, festivals.road_address),
        land_lot_address = COALESCE(EXCLUDED.land_lot_address, festivals.land_lot_address),
        latitude = COALESCE(EXCLUDED.latitude, festivals.latitude),
        longitude = COALESCE(EXCLUDED.longitude, festivals.longitude),
        reference_date = COALESCE(EXCLUDED.reference_date, festivals.reference_date),
        provider_institution_code = COALESCE(EXCLUDED.provider_institution_code, festivals.provider_institution_code),
        provider_institution_name = COALESCE(EXCLUDED.provider_institution_name, festivals.provider_institution_name),
        theme = EXCLUDED.theme,
        bloom_category = EXCLUDED.bloom_category,
        series_id = COALESCE(festivals.series_id, EXCLUDED.series_id),
        updated_at = now()
    WHERE festivals.source = 'PUBLIC_DATA'
      AND (
        festivals.end_date,
        festivals.starts_on,
        festivals.ends_on,
        festivals.host_organization,
        festivals.organizing_institution,
        festivals.supporting_institution,
        festivals.phone_number,
        festivals.homepage_url,
        festivals.road_address,
        festivals.land_lot_address,
        festivals.latitude,
        festivals.longitude,
        festivals.reference_date,
        festivals.provider_institution_code,
        festivals.provider_institution_name,
        festivals.theme,
        festivals.bloom_category,
        festivals.series_id
      ) IS DISTINCT FROM (
        COALESCE(EXCLUDED.end_date, festivals.end_date),
        COALESCE(EXCLUDED.starts_on, festivals.starts_on),
        COALESCE(EXCLUDED.ends_on, festivals.ends_on),
        COALESCE(EXCLUDED.host_organization, festivals.host_organization),
        COALESCE(EXCLUDED.organizing_institution, festivals.organizing_institution),
        COALESCE(EXCLUDED.supporting_institution, festivals.supporting_institution),
        COALESCE(EXCLUDED.phone_number, festivals.phone_number),
        COALESCE(EXCLUDED.homepage_url, festivals.homepage_url),
        COALESCE(EXCLUDED.road_address, festivals.road_address),
        COALESCE(EXCLUDED.land_lot_address, festivals.land_lot_address),
        COALESCE(EXCLUDED.latitude, festivals.latitude),
        COALESCE(EXCLUDED.longitude, festivals.longitude),
        COALESCE(EXCLUDED.reference_date, festivals.reference_date),
        COALESCE(EXCLUDED.provider_institution_code, festivals.provider_institution_code),
        COALESCE(EXCLUDED.provider_institution_name, festivals.provider_institution_name),
        EXCLUDED.theme,
        EXCLUDED.bloom_category,
        COALESCE(festivals.series_id, EXCLUDED.series_id)
      )
"""

private const val IS_EXPOSED = """
    (f.kind NOT IN :#{#exposure.publishRequiredKinds} OR EXISTS (
        SELECT 1 FROM FestivalEditorial e WHERE e.festivalId = f.id AND e.status = :#{#exposure.publishedStatus}
    ))
"""

private const val HAS_UNDECIDED_END = "(f.startsOn IS NOT NULL AND f.endsOn IS NULL AND f.kind IN :#{#exposure.undecidedEndKinds})"

private const val IS_EXPLORE_ENDED = """
    f.theme IS NOT NULL AND f.isDateConfirmed = true AND f.startsOn IS NOT NULL
    AND COALESCE(f.endsOn, f.startsOn) BETWEEN :from AND :to
    AND NOT $HAS_UNDECIDED_END
    AND f.kind NOT IN :#{#exposure.openEndedKinds}
    AND $IS_EXPOSED
"""

interface FestivalRepository : JpaRepository<Festival, Long>, FestivalSearch {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Festival f WHERE f.id = :id")
    fun findByIdForUpdate(@Param("id") id: Long): Festival?

    fun findByNameAndVenueAndStartDate(name: String, venue: String, startDate: String): Festival?

    fun findByKindInAndLatitudeBetweenAndLongitudeBetween(
        kinds: Collection<FestivalKind>,
        minLatitude: Double,
        maxLatitude: Double,
        minLongitude: Double,
        maxLongitude: Double,
    ): List<Festival>

    fun findTop500ByIdGreaterThanOrderByIdAsc(id: Long): List<Festival>

    /** 공개 축제의 id·수정 시각을 id 오름차순으로 (sitemap). */
    @Query("SELECT f.id AS id, f.updatedAt AS updatedAt FROM Festival f WHERE $IS_EXPOSED ORDER BY f.id ASC")
    fun findExposedLastModified(@Param("exposure") exposure: FestivalExposureCondition): List<LastModifiedRow>

    /** 좌표가 있는 [kind] 축제 (꽃 태깅 매칭 대상). */
    fun findByKindAndLatitudeIsNotNullAndLongitudeIsNotNull(kind: FestivalKind): List<Festival>

    @Query(
        """
            SELECT f FROM Festival f
            WHERE f.kind = :kind AND f.latitude IS NOT NULL AND f.longitude IS NOT NULL
              AND $IS_EXPOSED
        """,
    )
    fun findExposedWithCoordinates(
        @Param("kind") kind: FestivalKind,
        @Param("exposure") exposure: FestivalExposureCondition,
    ): List<Festival>

    // 상한으로 자를 때 화면 앞쪽 축제가 남도록 날짜 확정, 진행 중(종료일 순, 종료일 없는 명소는 뒤), 시작 전(시작일 순)으로 정렬한다.
    @Query(
        """
            SELECT f FROM Festival f
            WHERE f.theme IS NOT NULL
              AND (:bloomCategory IS NULL OR f.bloomCategory = :bloomCategory)
              AND f.startsOn <= :until
              AND ($HAS_UNDECIDED_END OR COALESCE(f.endsOn, f.startsOn) >= :today)
              AND $IS_EXPOSED
            ORDER BY
              CASE WHEN f.isDateConfirmed = true THEN 0 ELSE 1 END,
              CASE WHEN f.startsOn <= :today THEN 0 ELSE 1 END,
              CASE WHEN f.startsOn <= :today AND $HAS_UNDECIDED_END THEN 1 ELSE 0 END,
              CASE WHEN f.startsOn <= :today THEN COALESCE(f.endsOn, f.startsOn) ELSE f.startsOn END,
              f.id
        """,
    )
    fun findExploreCandidates(
        @Param("today") today: LocalDate,
        @Param("until") until: LocalDate,
        @Param("bloomCategory") bloomCategory: BloomCategory?,
        @Param("exposure") exposure: FestivalExposureCondition,
        pageable: Pageable,
    ): List<Festival>

    @Query(
        """
            SELECT DISTINCT YEAR(COALESCE(f.endsOn, f.startsOn)) FROM Festival f
            WHERE $IS_EXPLORE_ENDED
            ORDER BY YEAR(COALESCE(f.endsOn, f.startsOn)) DESC
        """,
    )
    fun findExploreEndedYears(
        @Param("from") from: LocalDate,
        @Param("to") to: LocalDate,
        @Param("exposure") exposure: FestivalExposureCondition,
    ): List<Int>

    @Query(
        """
            SELECT DISTINCT MONTH(COALESCE(f.endsOn, f.startsOn)) FROM Festival f
            WHERE $IS_EXPLORE_ENDED
            ORDER BY MONTH(COALESCE(f.endsOn, f.startsOn)) DESC
        """,
    )
    fun findExploreEndedMonths(
        @Param("from") from: LocalDate,
        @Param("to") to: LocalDate,
        @Param("exposure") exposure: FestivalExposureCondition,
    ): List<Int>

    @Query(
        """
            SELECT f FROM Festival f
            WHERE $IS_EXPLORE_ENDED
            ORDER BY COALESCE(f.endsOn, f.startsOn) DESC, f.id DESC
        """,
    )
    fun findExploreEnded(
        @Param("from") from: LocalDate,
        @Param("to") to: LocalDate,
        @Param("exposure") exposure: FestivalExposureCondition,
        pageable: Pageable,
    ): Page<Festival>

    /**
     * 좌표 범위(bbox) 안에서 [from]~[to] 기간과 하루라도 겹치는 모든 종류의 공개 축제. 종료일이 없으면 시작일을 종료일로 보되, 종료 미정 명소는 시작한 뒤 계속 넣는다.
     * 정확한 반경 판정과 정렬은 호출측(application)이 거리 계산으로 한다.
     */
    @Query(
        """
            SELECT f FROM Festival f
            WHERE f.latitude BETWEEN :minLat AND :maxLat
              AND f.longitude BETWEEN :minLng AND :maxLng
              AND f.startsOn <= :to
              AND ($HAS_UNDECIDED_END OR COALESCE(f.endsOn, f.startsOn) >= :from)
              AND $IS_EXPOSED
        """,
    )
    fun findInBoundingBoxOverlapping(
        @Param("minLat") minLat: Double,
        @Param("maxLat") maxLat: Double,
        @Param("minLng") minLng: Double,
        @Param("maxLng") maxLng: Double,
        @Param("from") from: LocalDate,
        @Param("to") to: LocalDate,
        @Param("exposure") exposure: FestivalExposureCondition,
    ): List<Festival>

    /**
     * 좌표 범위 안에서 종료 기준일이 [from] 이후인 공개 [kinds] 명소. 종료일이 없으면 시작일을 기준으로 하되, 종료 미정 명소는 계속 넣는다.
     * [openEndedKinds] 종류는 날짜와 관계없이 넣는다.
     */
    @Query(
        """
            SELECT f FROM Festival f
            WHERE f.kind IN :kinds
              AND f.latitude BETWEEN :minLat AND :maxLat
              AND f.longitude BETWEEN :minLng AND :maxLng
              AND (f.kind IN :openEndedKinds OR $HAS_UNDECIDED_END OR COALESCE(f.endsOn, f.startsOn) >= :from)
              AND $IS_EXPOSED
            ORDER BY f.id ASC
        """,
    )
    fun findInBoundingBoxEndingOnOrAfter(
        @Param("kinds") kinds: Collection<FestivalKind>,
        @Param("minLat") minLat: Double,
        @Param("maxLat") maxLat: Double,
        @Param("minLng") minLng: Double,
        @Param("maxLng") maxLng: Double,
        @Param("from") from: LocalDate,
        @Param("openEndedKinds") openEndedKinds: Collection<FestivalKind>,
        @Param("exposure") exposure: FestivalExposureCondition,
    ): List<Festival>

    /**
     * 원천 축제를 등록하거나 갱신한다. 원천 값이 그대로인 행은 건드리지 않아 `updated_at` 이 실제 변경 시각으로 남는다
     * (sitemap lastmod 로 쓰인다). 같은 키의 관리자 직접 등록 행(`source = 'MANUAL'`)은 덮어쓰지 않는다.
     * 반환값은 실제로 쓰인 행 수라 변경이 없으면 0 이다.
     */
    @Modifying
    @Query(value = FESTIVAL_UPSERT_SQL, nativeQuery = true)
    fun upsert(@Param("command") command: FestivalUpsertCommand): Int
}

data class FestivalUpsertCommand(
    val name: String,
    val venue: String,
    val startDate: String,
    val endDate: String?,
    val startsOn: LocalDate?,
    val endsOn: LocalDate?,
    val hostOrganization: String?,
    val organizingInstitution: String?,
    val supportingInstitution: String?,
    val phoneNumber: String?,
    val homepageUrl: String?,
    val roadAddress: String?,
    val landLotAddress: String?,
    val latitude: Double?,
    val longitude: Double?,
    val referenceDate: String?,
    val providerInstitutionCode: String?,
    val providerInstitutionName: String?,
    val theme: String?,
    val bloomCategory: String?,
    val seriesId: Long? = null,
)
