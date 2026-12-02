package com.peakda.server.domain.feed.application

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.common.page.toPageResponse
import com.peakda.server.common.exception.AuthorizationException
import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.domain.collection.application.FlowerSeasonCalendar
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.feed.entity.FeedFilter
import com.peakda.server.domain.spot.application.SpotRecordResponseAssembler
import com.peakda.server.domain.spot.application.SpotRecordView
import com.peakda.server.domain.spot.entity.SpotRecord
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.exception.SpotRecordNotFoundException
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import com.peakda.server.domain.user.repository.BlockRepository
import com.peakda.server.domain.user.repository.FollowRepository
import com.peakda.server.domain.user.repository.UserFavoriteCategoryRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import org.springframework.data.domain.PageRequest as SpringPageRequest

/**
 * 피드 조회(SCR-023/023b) — 게시된 스팟 기록을 전체 / 관심 식물(결정 B) / 팔로잉 축으로 필터링한다.
 * 전체 피드에는 도감 꽃 하나로 거르는 꽃 필터(SCR-023c·d)를 더할 수 있다.
 *
 * `listBySpot`(스팟별 기록, SCR-025b)은 [com.peakda.server.domain.spot.application.SpotRecordService] 를 그대로 재활용한다.
 */
@Service
class FeedService(
    private val spotRecordRepository: SpotRecordRepository,
    private val followRepository: FollowRepository,
    private val blockRepository: BlockRepository,
    private val userFavoriteCategoryRepository: UserFavoriteCategoryRepository,
    private val responseAssembler: SpotRecordResponseAssembler,
    private val clock: Clock = Clock.system(KST),
) {

    /** [flower] 는 [FeedFilter.ALL] 과만 함께 쓴다. 다른 탭과 섞으면 [InvalidFeedFilterException]. */
    @Transactional(readOnly = true)
    fun list(
        userId: Long?,
        filter: FeedFilter,
        pageRequest: PageRequest,
        flower: CollectionFlower? = null,
    ): PageResponse<SpotRecordView> {
        val pageable = pageRequest.toPageable(Sort.by(Sort.Direction.DESC, "createdAt"))
        if (userId == null && filter != FeedFilter.ALL) throw AuthorizationException(ErrorCode.UNAUTHORIZED)
        if (flower != null && filter != FeedFilter.ALL) throw InvalidFeedFilterException()
        val blockedIds = userId?.let { blockRepository.findBlockedIdsByBlockerId(it).toSet() }.orEmpty()
        val page = when (filter) {
            FeedFilter.ALL -> flower?.let { flowerPage(it, blockedIds, pageable) } ?: allPage(blockedIds, pageable)
            FeedFilter.FOLLOWING -> followingPage(requireNotNull(userId), blockedIds, pageable)
            FeedFilter.INTEREST -> interestPage(requireNotNull(userId), blockedIds, pageable)
        }
        val summariesById = responseAssembler.assembleViews(page.content, userId).associateBy { it.id }
        return page.map { record -> summariesById.getValue(requireNotNull(record.id)) }.toPageResponse()
    }

    /** 게시된 기록만 노출한다 — DRAFT id 를 추측해 남의 비공개 기록을 보는 것을 막는다. */
    @Transactional(readOnly = true)
    fun detail(recordId: Long, userId: Long?): SpotRecordView {
        val record = spotRecordRepository.findById(recordId).orElseThrow { SpotRecordNotFoundException() }
        if (record.status != SpotRecordStatus.PUBLISHED) throw SpotRecordNotFoundException()
        return responseAssembler.assembleView(record, userId)
    }

    /** 피드 작성자 중 [viewerId] 가 팔로우하는 사용자 id. 비로그인이면 비어 있다. */
    @Transactional(readOnly = true)
    fun followingAuthorIds(viewerId: Long?, authorIds: Collection<Long>): Set<Long> {
        if (viewerId == null || authorIds.isEmpty()) return emptySet()
        return followRepository.findFollowingTargetIds(viewerId, authorIds.distinct()).toSet()
    }

    /**
     * 꽃 필터의 이번 시즌 상태(SCR-023e). 이번 시즌에 방문한 게시 기록이 없으면 앱은 작년 기록 배너를 띄운다.
     * 시즌 기간은 [FlowerSeasonCalendar] 를 따르며, 평년 기간 데이터가 없는 꽃은 기간과 기록 여부가 null이다.
     */
    @Transactional(readOnly = true)
    fun season(flower: CollectionFlower): FeedSeasonView {
        val today = LocalDate.now(clock)
        val window = FlowerSeasonCalendar.currentSeason(flower, today)
            ?: return FeedSeasonView(flower, today, window = null, hasCurrentSeasonRecords = null)
        val hasRecords = spotRecordRepository.findIdsByStatusAndTaggedCollectionFlowerVisitedBetween(
            SpotRecordStatus.PUBLISHED,
            flower,
            window.start,
            window.end,
            SpringPageRequest.of(0, 1),
        ).isNotEmpty()
        return FeedSeasonView(flower, today, window, hasRecords)
    }

    private fun flowerPage(flower: CollectionFlower, blockedIds: Set<Long>, pageable: Pageable): Page<SpotRecord> =
        spotRecordRepository.findByStatusAndTaggedCollectionFlower(SpotRecordStatus.PUBLISHED, flower, blockedIds, pageable)

    private fun allPage(blockedIds: Set<Long>, pageable: Pageable): Page<SpotRecord> {
        if (blockedIds.isEmpty()) return spotRecordRepository.findByStatus(SpotRecordStatus.PUBLISHED, pageable)
        return spotRecordRepository.findByStatusAndUserIdNotIn(SpotRecordStatus.PUBLISHED, blockedIds, pageable)
    }

    private fun followingPage(userId: Long, blockedIds: Set<Long>, pageable: Pageable): Page<SpotRecord> {
        val followingIds = followRepository.findFollowingIds(userId) - blockedIds
        if (followingIds.isEmpty()) return Page.empty(pageable)
        return spotRecordRepository.findByUserIdInAndStatus(followingIds, SpotRecordStatus.PUBLISHED, pageable)
    }

    /** 사용자 관심 [BloomCategory] 로 분류된 식물이 태깅된 기록을 DB 에서 바로 페이징한다. */
    private fun interestPage(userId: Long, blockedIds: Set<Long>, pageable: Pageable): Page<SpotRecord> {
        val categories = userFavoriteCategoryRepository.findByIdUserId(userId).map { it.category }.toSet()
        if (categories.isEmpty()) return Page.empty(pageable)
        return spotRecordRepository.findByStatusAndTaggedBloomCategories(
            SpotRecordStatus.PUBLISHED,
            categories,
            blockedIds,
            pageable,
        )
    }

    private companion object {
        val KST: ZoneId = ZoneId.of("Asia/Seoul")
    }
}
