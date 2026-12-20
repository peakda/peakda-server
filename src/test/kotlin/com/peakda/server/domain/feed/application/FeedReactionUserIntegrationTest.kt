package com.peakda.server.domain.feed.application

import com.peakda.server.common.page.PageRequest
import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.spot.entity.SpotRecord
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.exception.SpotRecordNotFoundException
import com.peakda.server.domain.spot.repository.SpotRecordReactionRepository
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import com.peakda.server.domain.user.entity.Block
import com.peakda.server.domain.user.entity.Follow
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.repository.BlockRepository
import com.peakda.server.domain.user.repository.FollowRepository
import com.peakda.server.domain.user.repository.UserRepository
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.annotation.Transactional
import java.sql.Timestamp
import java.time.Instant

@Transactional
class FeedReactionUserIntegrationTest : IntegrationTestSupport() {
    @Autowired lateinit var service: FeedReactionUserService
    @Autowired lateinit var feedReactionService: FeedReactionService
    @Autowired lateinit var users: UserRepository
    @Autowired lateinit var records: SpotRecordRepository
    @Autowired lateinit var reactions: SpotRecordReactionRepository
    @Autowired lateinit var follows: FollowRepository
    @Autowired lateinit var blocks: BlockRepository
    @Autowired lateinit var jdbc: JdbcTemplate

    @Test
    fun `사람마다 한 줄로 가장 최근 반응 순서로 주고 이모지는 먼저 남긴 순서로 묶는다`() {
        val author = user("author", "작성자")
        val first = user("first", "첫사람")
        val second = user("second", "둘째")
        val recordId = publishedRecord(author)
        react(first, recordId, "HEART", "2026-12-01T00:00:00Z")
        react(second, recordId, "u:1f525", "2026-12-02T00:00:00Z")
        react(first, recordId, "u:1f338", "2026-12-03T00:00:00Z")

        val page = service.list(recordId, null, PageRequest())

        assertThat(page.totalElements).isEqualTo(2L)
        assertThat(page.content.map { it.userId }).containsExactly(first, second)
        assertThat(page.content[0].nickname).isEqualTo("첫사람")
        assertThat(page.content[0].emojis.map { it.key }).containsExactly("u:2764-fe0f", "u:1f338")
        assertThat(page.content[1].emojis.map { it.emoji }).containsExactly("🔥")
        assertThat(page.content).allMatch { !it.following }
    }

    @Test
    fun `페이지 크기만큼 사람을 주고 전체 수는 반응을 남긴 사람 수다`() {
        val author = user("paging-author", "작성자2")
        val recordId = publishedRecord(author)
        val reactors = (1..3).map { i -> user("paging-$i", "사람$i") }
        reactors.forEachIndexed { i, id -> react(id, recordId, "u:1f525", "2026-12-0${i + 1}T00:00:00Z") }
        react(reactors[0], recordId, "u:1f338", "2026-11-30T00:00:00Z")

        val firstPage = service.list(recordId, null, PageRequest(page = 0, size = 2))
        val secondPage = service.list(recordId, null, PageRequest(page = 1, size = 2))

        assertThat(firstPage.totalElements).isEqualTo(3L)
        assertThat(firstPage.hasNext).isTrue()
        assertThat(firstPage.content.map { it.userId }).containsExactly(reactors[2], reactors[1])
        assertThat(secondPage.content.map { it.userId }).containsExactly(reactors[0])
        assertThat(secondPage.hasNext).isFalse()
    }

    @Test
    fun `로그인 사용자가 차단한 사람은 목록과 수에서 빼고 팔로우 여부를 표시한다`() {
        val author = user("viewer-author", "작성자3")
        val viewer = user("viewer", "보는사람")
        val followed = user("followed", "팔로우됨")
        val blocked = user("blocked", "차단됨")
        val recordId = publishedRecord(author)
        react(followed, recordId, "u:1f525", "2026-12-01T00:00:00Z")
        react(blocked, recordId, "u:1f525", "2026-12-02T00:00:00Z")
        react(viewer, recordId, "u:1f525", "2026-12-03T00:00:00Z")
        follows.saveAndFlush(Follow(viewer, followed))
        blocks.saveAndFlush(Block(viewer, blocked))

        val asViewer = service.list(recordId, viewer, PageRequest())
        val anonymous = service.list(recordId, null, PageRequest())

        assertThat(asViewer.totalElements).isEqualTo(2L)
        assertThat(asViewer.content.map { it.userId to it.following })
            .containsExactly(viewer to false, followed to true)
        assertThat(anonymous.content.map { it.userId }).containsExactly(viewer, blocked, followed)
    }

    @Test
    fun `사용자 행이 없는 반응은 건너뛰고 예전 웃음 반응도 이모지로 바꾼다`() {
        val author = user("orphan-author", "작성자7")
        val smiler = user("smiler", "웃는사람")
        val recordId = publishedRecord(author)
        react(smiler, recordId, "SMILE", "2026-12-01T00:00:00Z")
        react(MISSING_USER_ID, recordId, "u:1f525", "2026-12-02T00:00:00Z")

        val page = service.list(recordId, null, PageRequest())

        assertThat(page.content.map { it.userId }).containsExactly(smiler)
        assertThat(page.content.single().emojis.map { it.key }).containsExactly("u:1f600")
    }

    @Test
    fun `반응이 없으면 빈 목록을 준다`() {
        val recordId = publishedRecord(user("empty-author", "작성자4"))

        val page = service.list(recordId, null, PageRequest())

        assertThat(page.content).isEmpty()
        assertThat(page.totalElements).isZero()
    }

    @Test
    fun `게시되지 않은 기록은 찾을 수 없다`() {
        val author = user("draft-author", "작성자5")
        val draftId = requireNotNull(records.saveAndFlush(SpotRecord(spotId = 1L, userId = author, status = SpotRecordStatus.DRAFT)).id)

        assertThatThrownBy { service.list(draftId, null, PageRequest()) }
            .isInstanceOf(SpotRecordNotFoundException::class.java)
    }

    @Test
    fun `탈퇴 정리는 그 사용자의 반응만 지운다`() {
        val author = user("withdraw-author", "작성자6")
        val leaving = user("leaving", "떠날사람")
        val staying = user("staying", "남는사람")
        val recordId = publishedRecord(author)
        react(leaving, recordId, "u:1f525", "2026-12-01T00:00:00Z")
        react(staying, recordId, "u:1f525", "2026-12-02T00:00:00Z")

        feedReactionService.deleteAllByUser(leaving)

        assertThat(service.list(recordId, null, PageRequest()).content.map { it.userId }).containsExactly(staying)
    }

    private fun user(providerId: String, nickname: String): Long =
        requireNotNull(users.saveAndFlush(User(OAuth2LoginType.KAKAO, "reaction-users-$providerId", nickname)).id)

    private fun publishedRecord(authorId: Long): Long =
        requireNotNull(records.saveAndFlush(SpotRecord(spotId = 1L, userId = authorId, status = SpotRecordStatus.PUBLISHED)).id)

    private fun react(userId: Long, recordId: Long, storageKey: String, at: String) {
        reactions.insertIfAbsent(userId, recordId, storageKey)
        jdbc.update(
            "UPDATE spot_record_reactions SET created_at = ? WHERE user_id = ? AND spot_record_id = ? AND reaction_type = ?",
            Timestamp.from(Instant.parse(at)), userId, recordId, storageKey,
        )
    }

    private companion object {
        const val MISSING_USER_ID = 987_654_321L
    }
}
