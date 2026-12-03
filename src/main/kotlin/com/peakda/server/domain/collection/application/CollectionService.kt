package com.peakda.server.domain.collection.application

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.page.PageResponse
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.collection.exception.InvalidCollectionYearException
import com.peakda.server.domain.spot.application.SpotRecordResponseAssembler
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import com.peakda.server.domain.user.exception.UserNotFoundException
import com.peakda.server.domain.user.repository.UserRepository
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import org.springframework.data.domain.PageRequest as SpringPageRequest

/**
 * 계절 도감(SCR-024·024h·j·k)과 꽃별 기록(SCR-024l·m).
 *
 * 수집 기준은 그 해 방문일로 게시한 기록에 그 꽃으로 연결된 식물이 1개 이상 태깅된 것이다.
 * 기록 하나에 꽃이 여럿이면 각각 채운다. 도감은 해마다 새로 시작하고 지난 해는 연도로 조회한다.
 * 본인과 타인 프로필이 같은 조회를 쓰며 게시(PUBLISHED) 기록만 센다.
 */
@Service
class CollectionService(
    private val userRepository: UserRepository,
    private val spotRecordRepository: SpotRecordRepository,
    private val responseAssembler: SpotRecordResponseAssembler,
    private val clock: Clock = Clock.system(KST),
) {

    @Transactional(readOnly = true)
    fun summary(targetUserId: Long, year: Int?): CollectionSummaryView {
        requireUser(targetUserId)
        val thisYear = LocalDate.now(clock).year
        val resolvedYear = resolveYear(year, thisYear)
        val collected = spotRecordRepository.findCollectedFlowers(
            targetUserId,
            SpotRecordStatus.PUBLISHED,
            LocalDate.of(resolvedYear, 1, 1),
            LocalDate.of(resolvedYear, 12, 31),
        ).toSet()
        val years = withThisYear(spotRecordRepository.findVisitedYears(targetUserId, SpotRecordStatus.PUBLISHED), thisYear)
        return CollectionSummaryView(targetUserId, resolvedYear, years, collected)
    }

    @Transactional(readOnly = true)
    fun flowerRecords(
        targetUserId: Long,
        viewerId: Long,
        flower: CollectionFlower,
        year: Int?,
        pageRequest: PageRequest,
    ): CollectionFlowerRecordsView {
        requireUser(targetUserId)
        val thisYear = LocalDate.now(clock).year
        val resolvedYear = resolveYear(year, thisYear)
        val from = LocalDate.of(resolvedYear, 1, 1)
        val to = LocalDate.of(resolvedYear, 12, 31)

        val page = spotRecordRepository.findByUserIdAndTaggedCollectionFlowerVisitedBetween(
            targetUserId, SpotRecordStatus.PUBLISHED, flower, from, to,
            pageRequest.toPageable(Sort.by(Sort.Order.desc("visitedDate"), Sort.Order.desc("id"))),
        )
        val first = spotRecordRepository.findByUserIdAndTaggedCollectionFlowerVisitedBetween(
            targetUserId, SpotRecordStatus.PUBLISHED, flower, from, to,
            SpringPageRequest.of(0, 1, Sort.by(Sort.Order.asc("visitedDate"), Sort.Order.asc("id"))),
        ).content.firstOrNull()

        // 첫 기록과 페이지 기록을 한 번에 조립해 스팟·사진 조회를 한 묶음으로 끝낸다.
        val viewsById = responseAssembler.assembleViews((page.content + listOfNotNull(first)).distinctBy { it.id }, viewerId)
            .associateBy { it.id }
        val years = withThisYear(
            spotRecordRepository.findVisitedYearsByTaggedCollectionFlower(targetUserId, SpotRecordStatus.PUBLISHED, flower),
            thisYear,
        )
        return CollectionFlowerRecordsView(
            userId = targetUserId,
            flower = flower,
            year = resolvedYear,
            years = years,
            firstRecord = first?.let { viewsById.getValue(requireNotNull(it.id)) },
            records = PageResponse.of(page.map { viewsById.getValue(requireNotNull(it.id)) }),
        )
    }

    private fun requireUser(userId: Long) {
        if (!userRepository.existsById(userId)) throw UserNotFoundException()
    }

    private fun resolveYear(year: Int?, thisYear: Int): Int {
        val resolved = year ?: thisYear
        if (resolved !in MIN_YEAR..thisYear) throw InvalidCollectionYearException()
        return resolved
    }

    /** 기록이 없어도 올해 칩은 항상 보이도록 올해를 더해 최신순으로 정렬한다. */
    private fun withThisYear(years: List<Int>, thisYear: Int): List<Int> =
        (years + thisYear).distinct().sortedDescending()

    private companion object {
        val KST: ZoneId = ZoneId.of("Asia/Seoul")
        const val MIN_YEAR = 2000
    }
}
