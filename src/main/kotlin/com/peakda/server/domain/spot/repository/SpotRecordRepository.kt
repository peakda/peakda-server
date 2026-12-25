package com.peakda.server.domain.spot.repository

import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.seasonal.entity.BloomCategory
import com.peakda.server.domain.spot.entity.SpotRecord
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.time.LocalDate

interface SpotRecordRepository : JpaRepository<SpotRecord, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from SpotRecord r where r.id = :id")
    fun findByIdForUpdate(id: Long): SpotRecord?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from SpotRecord r where r.id in :ids order by r.id")
    fun findByIdsForUpdate(ids: Collection<Long>): List<SpotRecord>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from SpotRecord r where r.userId = :userId order by r.id")
    fun findByUserIdForUpdate(userId: Long): List<SpotRecord>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from SpotRecord r where r.userId = :userId and r.status = :status")
    fun findByUserIdAndStatusForUpdate(userId: Long, status: SpotRecordStatus): SpotRecord?

    fun findByUserId(userId: Long): List<SpotRecord>
    fun findByUserIdAndStatus(userId: Long, status: SpotRecordStatus): SpotRecord?
    fun findBySpotId(spotId: Long, pageable: Pageable): Page<SpotRecord>
    fun findBySpotIdAndStatus(spotId: Long, status: SpotRecordStatus, pageable: Pageable): Page<SpotRecord>
    fun findBySpotIdInAndStatus(spotIds: Collection<Long>, status: SpotRecordStatus): List<SpotRecord>

    /**
     * 개화 단계가 있고 관측일이 [observedFrom] 이후(포함)인 [status] 기록. 관측일은 방문일이고,
     * 방문일이 없으면 작성 시각의 UTC 날짜다. 그래서 [createdFrom] 은 [observedFrom] 의 UTC 자정이어야 한다.
     */
    @Query(
        """
            SELECT r FROM SpotRecord r
            WHERE r.spotId IN :spotIds
              AND r.status = :status
              AND r.bloomStage IS NOT NULL
              AND (r.visitedDate >= :observedFrom OR (r.visitedDate IS NULL AND r.createdAt >= :createdFrom))
        """,
    )
    fun findBloomObservationsSince(
        @Param("spotIds") spotIds: Collection<Long>,
        @Param("status") status: SpotRecordStatus,
        @Param("observedFrom") observedFrom: LocalDate,
        @Param("createdFrom") createdFrom: Instant,
    ): List<SpotRecord>

    @Query(
        value = """
            SELECT DISTINCT ON (r.spot_id) r.spot_id AS "spotId", r.bloom_stage AS "bloomStage"
            FROM spot_records r
            WHERE r.spot_id IN (:spotIds)
              AND r.status = :status
              AND r.bloom_stage IS NOT NULL
              AND COALESCE(r.visited_date, CAST(r.created_at AT TIME ZONE 'UTC' AS date)) >= :observedFrom
              AND EXISTS (
                  SELECT 1
                  FROM spot_record_plants tag
                  JOIN plants p ON p.id = tag.plant_id
                  WHERE tag.spot_record_id = r.id AND p.bloom_category = :category
              )
            ORDER BY r.spot_id,
                     COALESCE(r.visited_date, CAST(r.created_at AT TIME ZONE 'UTC' AS date)) DESC,
                     r.created_at DESC, r.id DESC
        """,
        nativeQuery = true,
    )
    fun findLatestTaggedBloomStages(
        spotIds: Collection<Long>,
        status: String,
        category: String,
        observedFrom: LocalDate,
    ): List<SpotRecordBloomStageRow>

    @Query(
        "SELECT DISTINCT r.spotId FROM SpotRecord r WHERE r.userId = :userId AND r.status = :status AND r.publishedAt >= :since",
    )
    fun findDistinctSpotIdsPublishedSince(userId: Long, status: SpotRecordStatus, since: Instant): List<Long>

    fun countBySpotIdAndStatus(spotId: Long, status: SpotRecordStatus): Long
    fun findBySpotIdAndStatusOrderByCreatedAtDesc(
        spotId: Long,
        status: SpotRecordStatus,
        pageable: Pageable,
    ): Page<SpotRecord>
    fun findByUserIdAndStatusOrderByCreatedAtDesc(
        userId: Long,
        status: SpotRecordStatus,
        pageable: Pageable,
    ): Page<SpotRecord>

    /** 전체 피드(SCR-023 "전체" 탭) — 게시된 모든 기록. */
    fun findByStatus(status: SpotRecordStatus, pageable: Pageable): Page<SpotRecord>

    /** 전체 피드 — 차단한 작성자를 제외한 게시된 기록. */
    fun findByStatusAndUserIdNotIn(status: SpotRecordStatus, excludedUserIds: Collection<Long>, pageable: Pageable): Page<SpotRecord>

    /** 팔로잉 피드 — 지정한 작성자(주로 팔로잉 대상) 목록의 게시된 기록. */
    fun findByUserIdInAndStatus(userIds: Collection<Long>, status: SpotRecordStatus, pageable: Pageable): Page<SpotRecord>

    /**
     * 관심 식물 피드 — [categories] 중 하나로 분류된 식물이 태깅된 [status] 기록. [excludedUserIds] 가 작성한 기록은 뺀다.
     *
     * 태그는 EXISTS 로 확인해 한 기록에 여러 식물이 태깅돼도 한 번만 나오고, 후보 기록을 앱으로 미리 읽지 않고 DB 에서 바로 페이징한다.
     * 제외할 작성자가 없으면 [excludedUserIds] 에 빈 컬렉션을 넘기며, 이때는 작성자 조건이 없는 것과 같다.
     * 정렬은 [pageable] 의 Sort 를 따른다.
     */
    @Query(
        """
            SELECT r FROM SpotRecord r
            WHERE r.status = :status
              AND r.userId NOT IN :excludedUserIds
              AND EXISTS (
                  SELECT 1 FROM SpotRecordPlant tag, Plant p
                  WHERE tag.id.spotRecordId = r.id
                    AND p.id = tag.id.plantId
                    AND p.bloomCategory IN :categories
              )
        """,
    )
    fun findByStatusAndTaggedBloomCategories(
        @Param("status") status: SpotRecordStatus,
        @Param("categories") categories: Collection<BloomCategory>,
        @Param("excludedUserIds") excludedUserIds: Collection<Long>,
        pageable: Pageable,
    ): Page<SpotRecord>

    /**
     * 꽃 필터 피드 — [flower] 도감 항목으로 연결된 식물이 태깅된 [status] 기록. [excludedUserIds] 가 작성한 기록은 뺀다.
     *
     * 관심 식물 피드와 같은 방식(EXISTS)으로 한 기록에 같은 꽃 식물이 여러 개 태깅돼도 한 번만 나온다.
     * 제외할 작성자가 없으면 빈 컬렉션을 넘긴다. 정렬은 [pageable] 의 Sort 를 따른다.
     */
    @Query(
        """
            SELECT r FROM SpotRecord r
            WHERE r.status = :status
              AND r.userId NOT IN :excludedUserIds
              AND EXISTS (
                  SELECT 1 FROM SpotRecordPlant tag, Plant p
                  WHERE tag.id.spotRecordId = r.id
                    AND p.id = tag.id.plantId
                    AND p.collectionFlower = :flower
              )
        """,
    )
    fun findByStatusAndTaggedCollectionFlower(
        @Param("status") status: SpotRecordStatus,
        @Param("flower") flower: CollectionFlower,
        @Param("excludedUserIds") excludedUserIds: Collection<Long>,
        pageable: Pageable,
    ): Page<SpotRecord>

    /**
     * [flower] 가 태깅된 [status] 기록 중 방문일이 [from]~[to] 인 기록 id. 존재 여부만 볼 때 [pageable] 크기를 1로 넘긴다.
     */
    @Query(
        """
            SELECT r.id FROM SpotRecord r
            WHERE r.status = :status
              AND r.visitedDate BETWEEN :from AND :to
              AND EXISTS (
                  SELECT 1 FROM SpotRecordPlant tag, Plant p
                  WHERE tag.id.spotRecordId = r.id
                    AND p.id = tag.id.plantId
                    AND p.collectionFlower = :flower
              )
        """,
    )
    fun findIdsByStatusAndTaggedCollectionFlowerVisitedBetween(
        @Param("status") status: SpotRecordStatus,
        @Param("flower") flower: CollectionFlower,
        @Param("from") from: LocalDate,
        @Param("to") to: LocalDate,
        pageable: Pageable,
    ): List<Long>

    /** 계절 도감 — [userId] 의 [status] 기록 중 방문일이 [from]~[to] 인 기록에 태깅된 도감 꽃(중복 제거). */
    @Query(
        """
            SELECT DISTINCT p.collectionFlower
            FROM SpotRecord r, SpotRecordPlant tag, Plant p
            WHERE r.userId = :userId
              AND r.status = :status
              AND r.visitedDate BETWEEN :from AND :to
              AND tag.id.spotRecordId = r.id
              AND p.id = tag.id.plantId
              AND p.collectionFlower IS NOT NULL
        """,
    )
    fun findCollectedFlowers(
        @Param("userId") userId: Long,
        @Param("status") status: SpotRecordStatus,
        @Param("from") from: LocalDate,
        @Param("to") to: LocalDate,
    ): List<CollectionFlower>

    /** 계절 도감 연도 칩 — [userId] 의 [status] 기록이 있는 방문 연도(중복 제거). */
    @Query(
        """
            SELECT DISTINCT YEAR(r.visitedDate) FROM SpotRecord r
            WHERE r.userId = :userId
              AND r.status = :status
              AND r.visitedDate IS NOT NULL
        """,
    )
    fun findVisitedYears(
        @Param("userId") userId: Long,
        @Param("status") status: SpotRecordStatus,
    ): List<Int>

    /** 꽃별 기록 연도 칩 — [userId] 의 [flower] 태깅 [status] 기록이 있는 방문 연도(중복 제거). */
    @Query(
        """
            SELECT DISTINCT YEAR(r.visitedDate) FROM SpotRecord r
            WHERE r.userId = :userId
              AND r.status = :status
              AND r.visitedDate IS NOT NULL
              AND EXISTS (
                  SELECT 1 FROM SpotRecordPlant tag, Plant p
                  WHERE tag.id.spotRecordId = r.id
                    AND p.id = tag.id.plantId
                    AND p.collectionFlower = :flower
              )
        """,
    )
    fun findVisitedYearsByTaggedCollectionFlower(
        @Param("userId") userId: Long,
        @Param("status") status: SpotRecordStatus,
        @Param("flower") flower: CollectionFlower,
    ): List<Int>

    /**
     * 꽃별 기록(SCR-024l) — [userId] 의 [flower] 태깅 [status] 기록 중 방문일이 [from]~[to] 인 기록.
     * 정렬은 [pageable] 의 Sort 를 따른다(최신순 목록과 첫 기록 조회에 함께 쓴다).
     */
    @Query(
        """
            SELECT r FROM SpotRecord r
            WHERE r.userId = :userId
              AND r.status = :status
              AND r.visitedDate BETWEEN :from AND :to
              AND EXISTS (
                  SELECT 1 FROM SpotRecordPlant tag, Plant p
                  WHERE tag.id.spotRecordId = r.id
                    AND p.id = tag.id.plantId
                    AND p.collectionFlower = :flower
              )
        """,
    )
    fun findByUserIdAndTaggedCollectionFlowerVisitedBetween(
        @Param("userId") userId: Long,
        @Param("status") status: SpotRecordStatus,
        @Param("flower") flower: CollectionFlower,
        @Param("from") from: LocalDate,
        @Param("to") to: LocalDate,
        pageable: Pageable,
    ): Page<SpotRecord>

    /**
     * 여러 스팟의 게시 기록 수를 한 번에 집계한다. 찜 목록 카드의 "방문 기록 N" 표시용.
     */
    @Query(
        """
            SELECT r.spotId AS spotId, COUNT(r) AS recordCount
            FROM SpotRecord r
            WHERE r.spotId IN :spotIds
              AND r.status = :status
            GROUP BY r.spotId
        """,
    )
    fun countBySpotIdInAndStatus(
        @Param("spotIds") spotIds: Collection<Long>,
        @Param("status") status: SpotRecordStatus,
    ): List<SpotRecordCount>

    @Query(
        """
            SELECT r.userId AS userId, COUNT(r) AS recordCount
            FROM SpotRecord r
            WHERE r.userId IN :userIds
              AND r.status = :status
            GROUP BY r.userId
        """,
    )
    fun countByUserIdInAndStatus(
        @Param("userIds") userIds: Collection<Long>,
        @Param("status") status: SpotRecordStatus,
    ): List<UserRecordCount>

    /** [status] 기록이 있는 스팟별 마지막 기록 수정 시각 (sitemap). */
    @Query(
        """
            SELECT r.spotId AS spotId, MAX(r.updatedAt) AS lastModifiedAt
            FROM SpotRecord r
            WHERE r.status = :status
            GROUP BY r.spotId
        """,
    )
    fun findLastModifiedAtPerSpotByStatus(@Param("status") status: SpotRecordStatus): List<SpotRecordLastModifiedAt>

    @Query(
        value = """
            SELECT r.spot_id AS "spotId",
                   MAX(COALESCE(r.visited_date, CAST(r.created_at AT TIME ZONE 'Asia/Seoul' AS date))) AS "latestRecordDate"
            FROM spot_records r
            WHERE r.spot_id IN (:spotIds)
              AND r.status = :status
            GROUP BY r.spot_id
        """,
        nativeQuery = true,
    )
    fun findLatestRecordDates(
        @Param("spotIds") spotIds: Collection<Long>,
        @Param("status") status: String,
    ): List<SpotLatestRecordDate>
}

/** [SpotRecordRepository.countBySpotIdInAndStatus] 프로젝션. */
interface SpotRecordCount {
    val spotId: Long
    val recordCount: Long
}

/** [SpotRecordRepository.countByUserIdInAndStatus] 프로젝션. */
interface UserRecordCount {
    val userId: Long
    val recordCount: Long
}

/** [SpotRecordRepository.findLastModifiedAtPerSpotByStatus] 프로젝션. */
interface SpotRecordLastModifiedAt {
    val spotId: Long
    val lastModifiedAt: Instant
}

interface SpotLatestRecordDate {
    val spotId: Long
    val latestRecordDate: LocalDate
}

interface SpotRecordBloomStageRow {
    val spotId: Long
    val bloomStage: String
}
