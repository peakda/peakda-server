package com.peakda.server.domain.feed.application

import com.peakda.server.common.exception.AuthorizationException
import com.peakda.server.common.page.PageRequest
import com.peakda.server.domain.feed.entity.FeedFilter
import com.peakda.server.domain.seasonal.entity.BloomCategory
import com.peakda.server.domain.spot.application.SpotRecordResponseAssembler
import com.peakda.server.domain.spot.entity.SpotRecord
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.exception.SpotRecordNotFoundException
import com.peakda.server.domain.spot.application.SpotRecordView
import com.peakda.server.domain.spot.application.SpotView
import com.peakda.server.domain.spot.application.UserView
import com.peakda.server.domain.spot.application.LegacyReactionOverview
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import com.peakda.server.domain.user.entity.UserFavoriteCategory
import com.peakda.server.domain.user.entity.UserFavoriteCategoryId
import com.peakda.server.domain.user.repository.BlockRepository
import com.peakda.server.domain.user.repository.FollowRepository
import com.peakda.server.domain.user.repository.UserFavoriteCategoryRepository
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Sort
import org.springframework.test.util.ReflectionTestUtils
import java.util.Optional
import org.springframework.data.domain.PageRequest as SpringPageRequest

class FeedServiceTest {

    private val spotRecordRepository = mock(SpotRecordRepository::class.java)
    private val followRepository = mock(FollowRepository::class.java)
    private val blockRepository = mock(BlockRepository::class.java)
    private val userFavoriteCategoryRepository = mock(UserFavoriteCategoryRepository::class.java)
    private val responseAssembler = mock(SpotRecordResponseAssembler::class.java)

    private val service = FeedService(
        spotRecordRepository,
        followRepository,
        blockRepository,
        userFavoriteCategoryRepository,
        responseAssembler,
    )

    private val sort = Sort.by(Sort.Direction.DESC, "createdAt")

    @Test
    fun `all 필터는 게시된 모든 기록을 최신순으로 조회한다`() {
        val record = record(1L)
        val pageable = SpringPageRequest.of(0, 20, sort)
        `when`(spotRecordRepository.findByStatus(SpotRecordStatus.PUBLISHED, pageable))
            .thenReturn(PageImpl(listOf(record), pageable, 1))
        `when`(responseAssembler.assembleViews(listOf(record), USER_ID)).thenReturn(listOf(view(1L)))

        val response = service.list(USER_ID, FeedFilter.ALL, PageRequest(page = 0, size = 20))

        assertThat(response.content).extracting<Long> { it.id }.containsExactly(1L)
    }

    @Test
    fun `익명 사용자는 전체 피드를 조회할 수 있다`() {
        val record = record(1L)
        val pageable = SpringPageRequest.of(0, 20, sort)
        `when`(spotRecordRepository.findByStatus(SpotRecordStatus.PUBLISHED, pageable))
            .thenReturn(PageImpl(listOf(record), pageable, 1))
        `when`(responseAssembler.assembleViews(listOf(record), null)).thenReturn(listOf(view(1L)))

        val response = service.list(null, FeedFilter.ALL, PageRequest(page = 0, size = 20))

        assertThat(response.content).extracting<Long> { it.id }.containsExactly(1L)
    }

    @Test
    fun `익명 사용자가 개인화 피드를 요청하면 인증 오류를 반환한다`() {
        assertThatThrownBy { service.list(null, FeedFilter.FOLLOWING, PageRequest(page = 0, size = 20)) }
            .isInstanceOf(com.peakda.server.common.exception.AuthorizationException::class.java)
    }

    @Test
    fun `following 필터는 팔로잉이 없으면 빈 페이지를 반환한다`() {
        `when`(followRepository.findFollowingIds(USER_ID)).thenReturn(emptyList())

        val response = service.list(USER_ID, FeedFilter.FOLLOWING, PageRequest(page = 0, size = 20))

        assertThat(response.content).isEmpty()
    }

    @Test
    fun `following 필터는 팔로잉 대상의 게시 기록을 조회한다`() {
        val record = record(2L)
        val pageable = SpringPageRequest.of(0, 20, sort)
        `when`(followRepository.findFollowingIds(USER_ID)).thenReturn(listOf(FOLLOWING_ID))
        `when`(spotRecordRepository.findByUserIdInAndStatus(listOf(FOLLOWING_ID), SpotRecordStatus.PUBLISHED, pageable))
            .thenReturn(PageImpl(listOf(record), pageable, 1))
        `when`(responseAssembler.assembleViews(listOf(record), USER_ID)).thenReturn(listOf(view(2L)))

        val response = service.list(USER_ID, FeedFilter.FOLLOWING, PageRequest(page = 0, size = 20))

        assertThat(response.content).extracting<Long> { it.id }.containsExactly(2L)
    }

    @Test
    fun `익명 사용자는 관심 식물 피드를 조회할 수 없다`() {
        assertThatThrownBy { service.list(null, FeedFilter.INTEREST, PageRequest(page = 0, size = 20)) }
            .isInstanceOf(AuthorizationException::class.java)
    }

    @Test
    fun `interest 필터는 관심 카테고리가 없으면 빈 페이지를 반환한다`() {
        `when`(userFavoriteCategoryRepository.findByIdUserId(USER_ID)).thenReturn(emptyList())

        val response = service.list(USER_ID, FeedFilter.INTEREST, PageRequest(page = 0, size = 20))

        assertThat(response.content).isEmpty()
    }

    @Test
    fun `interest 필터는 관심 카테고리로 태깅된 게시 기록을 DB 페이징으로 조회한다`() {
        val record = record(3L)
        val pageable = SpringPageRequest.of(0, 20, sort)
        `when`(userFavoriteCategoryRepository.findByIdUserId(USER_ID))
            .thenReturn(listOf(favoriteCategory(USER_ID, BloomCategory.CHERRY)))
        `when`(
            spotRecordRepository.findByStatusAndTaggedBloomCategories(
                SpotRecordStatus.PUBLISHED,
                setOf(BloomCategory.CHERRY),
                emptySet(),
                pageable,
            ),
        ).thenReturn(PageImpl(listOf(record), pageable, 1))
        `when`(responseAssembler.assembleViews(listOf(record), USER_ID)).thenReturn(listOf(view(3L)))

        val response = service.list(USER_ID, FeedFilter.INTEREST, PageRequest(page = 0, size = 20))

        assertThat(response.content).extracting<Long> { it.id }.containsExactly(3L)
    }

    @Test
    fun `all 필터는 차단한 사용자의 게시글을 제외한다`() {
        val record = record(1L)
        val pageable = SpringPageRequest.of(0, 20, sort)
        `when`(blockRepository.findBlockedIdsByBlockerId(USER_ID)).thenReturn(listOf(BLOCKED_ID))
        `when`(spotRecordRepository.findByStatusAndUserIdNotIn(SpotRecordStatus.PUBLISHED, setOf(BLOCKED_ID), pageable))
            .thenReturn(PageImpl(listOf(record), pageable, 1))
        `when`(responseAssembler.assembleViews(listOf(record), USER_ID)).thenReturn(listOf(view(1L)))

        val response = service.list(USER_ID, FeedFilter.ALL, PageRequest(page = 0, size = 20))

        assertThat(response.content).extracting<Long> { it.id }.containsExactly(1L)
    }

    @Test
    fun `following 필터는 팔로잉 중이어도 차단한 사용자는 제외한다`() {
        `when`(followRepository.findFollowingIds(USER_ID)).thenReturn(listOf(BLOCKED_ID))
        `when`(blockRepository.findBlockedIdsByBlockerId(USER_ID)).thenReturn(listOf(BLOCKED_ID))

        val response = service.list(USER_ID, FeedFilter.FOLLOWING, PageRequest(page = 0, size = 20))

        assertThat(response.content).isEmpty()
    }

    @Test
    fun `interest 필터는 차단한 사용자를 조회 조건에서 제외한다`() {
        val pageable = SpringPageRequest.of(0, 20, sort)
        `when`(blockRepository.findBlockedIdsByBlockerId(USER_ID)).thenReturn(listOf(BLOCKED_ID))
        `when`(userFavoriteCategoryRepository.findByIdUserId(USER_ID))
            .thenReturn(listOf(favoriteCategory(USER_ID, BloomCategory.CHERRY)))
        `when`(
            spotRecordRepository.findByStatusAndTaggedBloomCategories(
                SpotRecordStatus.PUBLISHED,
                setOf(BloomCategory.CHERRY),
                setOf(BLOCKED_ID),
                pageable,
            ),
        ).thenReturn(PageImpl(emptyList(), pageable, 0))
        `when`(responseAssembler.assembleViews(emptyList(), USER_ID)).thenReturn(emptyList())

        val response = service.list(USER_ID, FeedFilter.INTEREST, PageRequest(page = 0, size = 20))

        assertThat(response.content).isEmpty()
        verify(spotRecordRepository).findByStatusAndTaggedBloomCategories(
            SpotRecordStatus.PUBLISHED,
            setOf(BloomCategory.CHERRY),
            setOf(BLOCKED_ID),
            pageable,
        )
    }

    @Test
    fun `게시된 기록 상세는 정상 조회된다`() {
        val record = record(1L, status = SpotRecordStatus.PUBLISHED)
        `when`(spotRecordRepository.findById(1L)).thenReturn(Optional.of(record))
        `when`(responseAssembler.assembleView(record, USER_ID)).thenReturn(view(1L))

        val response = service.detail(1L, USER_ID)

        assertThat(response.id).isEqualTo(1L)
    }

    @Test
    fun `DRAFT 기록 상세 조회는 404 로 처리한다`() {
        val record = record(1L, status = SpotRecordStatus.DRAFT)
        `when`(spotRecordRepository.findById(1L)).thenReturn(Optional.of(record))

        assertThatThrownBy { service.detail(1L, USER_ID) }.isInstanceOf(SpotRecordNotFoundException::class.java)
    }

    @Test
    fun `존재하지 않는 기록 상세 조회는 404 로 처리한다`() {
        `when`(spotRecordRepository.findById(99L)).thenReturn(Optional.empty())

        assertThatThrownBy { service.detail(99L, USER_ID) }.isInstanceOf(SpotRecordNotFoundException::class.java)
    }

    // --- fixtures ---

    private fun record(id: Long, status: SpotRecordStatus = SpotRecordStatus.PUBLISHED): SpotRecord {
        val record = SpotRecord(spotId = 100L, userId = FOLLOWING_ID, status = status)
        ReflectionTestUtils.setField(record, "id", id)
        return record
    }

    private fun view(id: Long) = SpotRecordView(
        id = id,
        spot = SpotView(100L, SpotType.LOCAL, "남산", null, null),
        user = UserView(FOLLOWING_ID, "user", null),
        visitedDate = null,
        bloomStage = null,
        memo = null,
        contentLink = null,
        plants = emptyList(),
        photos = emptyList(),
        status = SpotRecordStatus.PUBLISHED,
        publishedAt = null,
        createdAt = java.time.Instant.EPOCH,
        updatedAt = java.time.Instant.EPOCH,
        legacyReactions = LegacyReactionOverview(emptyList(), emptySet()),
    )

    private fun favoriteCategory(userId: Long, category: BloomCategory) =
        UserFavoriteCategory(UserFavoriteCategoryId(userId, category))

    companion object {
        private const val USER_ID = 1L
        private const val FOLLOWING_ID = 2L
        private const val BLOCKED_ID = 3L
    }
}
