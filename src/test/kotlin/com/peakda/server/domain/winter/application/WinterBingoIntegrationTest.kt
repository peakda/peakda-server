package com.peakda.server.domain.winter.application

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.auth.session.entity.AuthSession
import com.peakda.server.domain.auth.session.entity.SessionClientType
import com.peakda.server.domain.auth.session.repository.AuthSessionRepository
import com.peakda.server.domain.spot.application.SpotFavoriteService
import com.peakda.server.domain.spot.application.SpotMissionTracker
import com.peakda.server.domain.spot.application.SpotRecordService
import com.peakda.server.domain.spot.application.WinterSpotService
import com.peakda.server.domain.spot.entity.Spot
import com.peakda.server.domain.spot.entity.SpotRecord
import com.peakda.server.domain.spot.entity.SpotRecordPhoto
import com.peakda.server.domain.spot.entity.SpotRecordStatus
import com.peakda.server.domain.spot.entity.SpotType
import com.peakda.server.domain.spot.entity.SpotWinterCategory
import com.peakda.server.domain.spot.entity.WinterCategory
import com.peakda.server.domain.spot.repository.SpotRecordPhotoRepository
import com.peakda.server.domain.spot.repository.SpotRecordRepository
import com.peakda.server.domain.spot.repository.SpotRepository
import com.peakda.server.domain.spot.repository.SpotWinterCategoryRepository
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.repository.UserRepository
import com.peakda.server.domain.winter.entity.WinterMission
import com.peakda.server.domain.winter.entity.WinterMission.RECORD_SUNRISE
import com.peakda.server.domain.winter.entity.WinterMission.RECORD_TREE
import com.peakda.server.domain.winter.entity.WinterMission.RECORD_TWO_SPOTS
import com.peakda.server.domain.winter.entity.WinterMission.RECORD_WINTER
import com.peakda.server.domain.winter.entity.WinterMission.SAVE_SPOT
import com.peakda.server.domain.winter.entity.WinterMission.TOGETHER_RECOMMEND
import com.peakda.server.domain.winter.entity.WinterMission.TOGETHER_TEST
import com.peakda.server.domain.winter.entity.WinterMission.WINTER_TEST
import com.peakda.server.domain.winter.entity.WinterTogetherRole
import com.peakda.server.domain.winter.entity.WinterType
import com.peakda.server.domain.winter.exception.WinterBingoNotStartedException
import com.peakda.server.domain.winter.exception.WinterEventEndedException
import com.peakda.server.domain.winter.exception.WinterInviteInvalidException
import com.peakda.server.domain.winter.exception.WinterInviteNotFoundException
import com.peakda.server.domain.winter.repository.WinterBingoBoardRepository
import com.peakda.server.domain.winter.repository.WinterBingoCompletionRepository
import com.peakda.server.domain.winter.repository.WinterInviteRepository
import com.peakda.server.domain.winter.repository.WinterTestResultRepository
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.event.ApplicationEvents
import org.springframework.test.context.event.RecordApplicationEvents
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Transactional
@RecordApplicationEvents
class WinterBingoIntegrationTest : IntegrationTestSupport() {

    @Autowired lateinit var testResultService: WinterTestResultService
    @Autowired lateinit var bingoService: WinterBingoService
    @Autowired lateinit var inviteService: WinterInviteService
    @Autowired lateinit var userDataService: WinterUserDataService
    @Autowired lateinit var favoriteService: SpotFavoriteService
    @Autowired lateinit var recordService: SpotRecordService
    @Autowired lateinit var missionTracker: SpotMissionTracker
    @Autowired lateinit var winterSpotService: WinterSpotService
    @Autowired lateinit var evaluator: WinterMissionEvaluator
    @Autowired lateinit var recorder: WinterBingoRecorder
    @Autowired lateinit var togetherService: WinterTogetherService
    @Autowired lateinit var boards: WinterBingoBoardRepository
    @Autowired lateinit var completions: WinterBingoCompletionRepository
    @Autowired lateinit var invites: WinterInviteRepository
    @Autowired lateinit var testResults: WinterTestResultRepository
    @Autowired lateinit var users: UserRepository
    @Autowired lateinit var spots: SpotRepository
    @Autowired lateinit var winterCategories: SpotWinterCategoryRepository
    @Autowired lateinit var records: SpotRecordRepository
    @Autowired lateinit var photos: SpotRecordPhotoRepository
    @Autowired lateinit var sessions: AuthSessionRepository
    @Autowired lateinit var jdbc: JdbcTemplate
    @Autowired lateinit var events: ApplicationEvents

    @Test
    fun `판을 시작하면 이미 한 테스트와 찜과 기록을 소급하고 다시 시작해도 그대로다`() {
        val user = user()
        val tree = winterSpot(WinterCategory.TREE)
        val sunrise = winterSpot(WinterCategory.SUNRISE)
        saveResult(user, WinterType.CFM)
        favoriteService.add(user, tree, TODAY)
        publish(user, tree)
        publish(user, sunrise)
        assertThat(bingoService.get(user)).isNull()

        val board = bingoService.start(user)

        assertThat(board.missions()).containsExactlyInAnyOrder(
            WINTER_TEST, SAVE_SPOT, RECORD_WINTER, RECORD_TREE, RECORD_SUNRISE, RECORD_TWO_SPOTS,
        )
        assertThat(bingoService.start(user)).isEqualTo(board)
    }

    @Test
    fun `기준 시각 전의 찜과 기록, 겨울 명소가 아닌 곳은 소급하지 않는다`() {
        val user = user()
        val tree = winterSpot(WinterCategory.TREE)
        favoriteService.add(user, tree, TODAY)
        publish(user, tree)
        jdbc.update("UPDATE spot_favorites SET created_at = ? WHERE user_id = ?", BEFORE_BACKFILL, user)
        jdbc.update("UPDATE spot_records SET published_at = ? WHERE user_id = ?", BEFORE_BACKFILL, user)
        publish(user, spot())
        favoriteService.add(user, spot(), TODAY)

        assertThat(bingoService.start(user).completed).isEmpty()
    }

    @Test
    fun `기록을 게시하면 해당하는 칸을 한꺼번에 채우고 새로 채운 칸만 알려 준다`() {
        val user = user()
        bingoService.start(user)
        val tree = winterSpot(WinterCategory.TREE)

        assertThat(publish(user, tree)).containsExactly("record_winter", "record_tree")
        assertThat(publish(user, tree)).isEmpty()
        assertThat(publish(user, winterSpot(WinterCategory.WINTER))).containsExactly("record_two_spots")
        assertThat(publish(user, spot())).isEmpty()
    }

    @Test
    fun `찜을 풀거나 기록을 지워도 채운 칸은 남는다`() {
        val user = user()
        bingoService.start(user)
        val tree = winterSpot(WinterCategory.TREE)
        favoriteService.add(user, tree, TODAY)
        publish(user, tree)

        favoriteService.remove(user, tree)
        records.deleteAll(records.findByUserId(user))

        assertThat(bingoService.start(user).missions()).containsExactlyInAnyOrder(SAVE_SPOT, RECORD_WINTER, RECORD_TREE)
    }

    @Test
    fun `판을 시작하지 않은 사용자의 찜과 기록은 칸을 만들지 않는다`() {
        val user = user()
        val tree = winterSpot(WinterCategory.TREE)
        favoriteService.add(user, tree, TODAY)

        assertThat(publish(user, tree)).isEmpty()
        assertThat(completions.findByUserId(user)).isEmpty()
        assertThat(bingoService.get(user)).isNull()
    }

    @Test
    fun `테스트 결과는 더 최근 것만 덮고 미래 시각은 서버 시각으로 자른다`() {
        val user = user()
        val first = Instant.parse("2026-12-20T00:00:00Z")
        testResultService.save(SaveWinterTestResultCommand(user, WinterType.CFM, first, null))

        val older = testResultService.save(SaveWinterTestResultCommand(user, WinterType.OPR, first.minusSeconds(60), null))
        val unknown = testResultService.save(SaveWinterTestResultCommand(user, WinterType.OPR, null, null))
        val future = testResultService.save(SaveWinterTestResultCommand(user, WinterType.OPM, Instant.now().plusSeconds(86_400), null))

        assertThat(older.winterType).isEqualTo(WinterType.CFM)
        assertThat(unknown.winterType).isEqualTo(WinterType.CFM)
        assertThat(unknown.testedAt).isEqualTo(first)
        assertThat(future.winterType).isEqualTo(WinterType.OPM)
        assertThat(future.testedAt).isBeforeOrEqualTo(Instant.now())
    }

    @Test
    fun `친구가 초대 코드로 테스트하면 두 사람의 칸을 함께 채우고 친구의 판을 만든다`() {
        val inviter = user("민지")
        val friend = user("예림")
        saveResult(inviter, WinterType.CFM)
        bingoService.start(inviter)
        val code = inviteService.issue(inviter, TOGETHER_TEST, null).code
        assertThat(bingoService.get(inviter)!!.waiting).containsExactly(TOGETHER_TEST)

        val result = testResultService.save(SaveWinterTestResultCommand(friend, WinterType.OPR, NOW, code))

        assertThat(result.togetherCompleted).isTrue()
        assertThat(result.bingo!!.missions()).containsExactlyInAnyOrder(WINTER_TEST, TOGETHER_TEST)
        assertThat(result.bingo!!.togetherNotice).isEqualTo(WinterBingoView.TogetherNotice(TOGETHER_TEST, WinterTogetherRole.INVITEE))
        val inviterBoard = bingoService.get(inviter)!!
        assertThat(inviterBoard.waiting).isEmpty()
        assertThat(inviterBoard.completed.single { it.mission == TOGETHER_TEST }.partner)
            .isEqualTo(WinterBingoView.Partner(users.findById(friend).get().nickname, WinterType.OPR))
        assertThat(events.stream(WinterTogetherCompletedEvent::class.java).toList())
            .containsExactly(WinterTogetherCompletedEvent(inviter, friend, TOGETHER_TEST))

        assertThat(bingoService.markNoticesSeen(inviter, null, TOGETHER_TEST).togetherNotice).isNull()
        assertThat(bingoService.get(friend)!!.togetherNotice).isNotNull()
    }

    @Test
    fun `초대한 사람이 나중에 테스트해도 기다리던 친구와 이어지고 두 번째 친구는 인정하지 않는다`() {
        val inviter = user()
        val first = user()
        val second = user()
        bingoService.start(inviter)
        val code = inviteService.issue(inviter, TOGETHER_TEST, null).code
        saveResult(first, WinterType.OPR)
        saveResult(second, WinterType.OPM)
        assertThat(inviteService.accept(code, first).togetherCompleted).isFalse()
        assertThat(inviteService.accept(code, second).togetherCompleted).isFalse()

        assertThat(saveResult(inviter, WinterType.CFM).togetherCompleted).isTrue()

        assertThat(completions.findByUserIdAndMission(inviter, TOGETHER_TEST)!!.partnerUserId).isEqualTo(first)
        assertThat(completions.findByUserIdAndMission(second, TOGETHER_TEST)).isNull()
        assertThat(inviteService.accept(code, second).togetherCompleted).isFalse()
    }

    @Test
    fun `추천한 명소를 친구가 찜하면 함께 칸을 채운다`() {
        val inviter = user()
        val friend = user()
        val tree = winterSpot(WinterCategory.TREE)
        val other = winterSpot(WinterCategory.SNOW)
        bingoService.start(inviter)
        val code = inviteService.issue(inviter, TOGETHER_RECOMMEND, tree).code
        assertThat(inviteService.issue(inviter, TOGETHER_RECOMMEND, tree).code).isEqualTo(code)
        assertThat(inviteService.get(code).spot!!.id).isEqualTo(tree)
        assertThat(inviteService.accept(code, friend).togetherCompleted).isFalse()

        favoriteService.add(friend, other, TODAY)
        assertThat(bingoService.get(friend)).isNull()
        favoriteService.add(friend, tree, TODAY)

        assertThat(bingoService.get(friend)!!.missions()).containsExactlyInAnyOrder(SAVE_SPOT, TOGETHER_RECOMMEND)
        assertThat(bingoService.get(inviter)!!.missions()).containsExactly(TOGETHER_RECOMMEND)
    }

    @Test
    fun `본인 초대와 같은 기기의 다른 계정은 함께 칸을 채우지 못한다`() {
        val inviter = user()
        val sameDevice = user()
        listOf(inviter, sameDevice).forEach { session(it, "shared-device") }
        saveResult(inviter, WinterType.CFM)
        bingoService.start(inviter)
        val code = inviteService.issue(inviter, TOGETHER_TEST, null).code

        assertThat(inviteService.accept(code, inviter).togetherCompleted).isFalse()
        assertThat(testResultService.save(SaveWinterTestResultCommand(sameDevice, WinterType.OPR, NOW, code)).togetherCompleted).isFalse()
        assertThat(bingoService.get(inviter)!!.missions()).containsExactly(WINTER_TEST)
    }

    @Test
    fun `잘못된 초대는 거절하되 테스트 결과는 저장한다`() {
        val user = user()
        assertThatThrownBy { inviteService.issue(user, TOGETHER_TEST, null) }.isInstanceOf(WinterBingoNotStartedException::class.java)
        bingoService.start(user)
        assertThatThrownBy { inviteService.issue(user, SAVE_SPOT, null) }.isInstanceOf(WinterInviteInvalidException::class.java)
        assertThatThrownBy { inviteService.issue(user, TOGETHER_RECOMMEND, spot()) }.isInstanceOf(WinterInviteInvalidException::class.java)
        assertThatThrownBy { inviteService.get("unknown") }.isInstanceOf(WinterInviteNotFoundException::class.java)

        val result = testResultService.save(SaveWinterTestResultCommand(user, WinterType.OPR, NOW, "unknown"))

        assertThat(result.winterType).isEqualTo(WinterType.OPR)
        assertThat(result.togetherCompleted).isFalse()
    }

    @Test
    fun `첫 줄과 아홉 칸 완성을 한 번씩만 알린다`() {
        val user = user()
        val friend = user()
        val spot = winterSpot(WinterCategory.TREE, WinterCategory.SNOW, WinterCategory.SUNRISE)
        bingoService.start(user)
        saveResult(friend, WinterType.OPR)

        publish(user, spot)
        assertThat(progressed()).isEmpty()
        saveResult(user, WinterType.CFM)
        favoriteService.add(user, spot, TODAY)
        publish(user, winterSpot(WinterCategory.WINTER))
        assertThat(progressed().map { it.firstLine to it.allClear }).containsExactly(true to false)

        inviteService.accept(inviteService.issue(user, TOGETHER_TEST, null).code, friend)
        inviteService.accept(inviteService.issue(user, TOGETHER_RECOMMEND, spot).code, friend)
        favoriteService.add(friend, spot, TODAY)

        assertThat(bingoService.get(user)!!.completed).hasSize(WinterMission.entries.size)
        assertThat(progressed().filter { it.userId == user }.map { it.firstLine to it.allClear })
            .containsExactly(true to false, false to true)
    }

    @Test
    fun `확인한 줄 수는 실제 줄 수를 넘지 않고 줄지 않는다`() {
        val user = user()
        bingoService.start(user)
        assertThat(bingoService.markNoticesSeen(user, 3, null).seenLineCount).isZero()

        publish(user, winterSpot(WinterCategory.TREE, WinterCategory.SNOW, WinterCategory.SUNRISE))
        publish(user, winterSpot(WinterCategory.WINTER))

        assertThat(bingoService.markNoticesSeen(user, 5, null).seenLineCount).isEqualTo(1)
        assertThat(bingoService.markNoticesSeen(user, 0, null).seenLineCount).isEqualTo(1)
    }

    @Test
    fun `마감 뒤에는 결과만 저장하고 칸과 초대는 바뀌지 않는다`() {
        val user = user()
        bingoService.start(user)
        val ended = WinterEventProperties(endsAt = Instant.now().minusSeconds(1))
        val endedBingo = WinterBingoService(boards, completions, invites, testResults, users, recorder, ended)
        val endedTests = WinterTestResultService(testResults, invites, togetherService, recorder, endedBingo, ended)
        val endedInvites = WinterInviteService(
            invites, boards, testResults, spots, winterSpotService, users, togetherService, endedBingo, ended,
        )
        val endedTracker = WinterMissionTracker(winterSpotService, evaluator, recorder, togetherService, ended)

        val result = endedTests.save(SaveWinterTestResultCommand(user, WinterType.OPR, NOW, null))
        val tree = winterSpot(WinterCategory.TREE)
        publishDirectly(user, tree)

        assertThat(result.winterType).isEqualTo(WinterType.OPR)
        assertThat(endedTracker.onRecordPublished(user, tree)).isEmpty()
        assertThat(endedBingo.start(user).completed).isEmpty()
        assertThatThrownBy { endedBingo.start(user()) }.isInstanceOf(WinterEventEndedException::class.java)
        assertThatThrownBy { endedInvites.issue(user, TOGETHER_TEST, null) }.isInstanceOf(WinterEventEndedException::class.java)
    }

    @Test
    fun `탈퇴하면 내 빙고 자료를 지우고 함께 채운 친구의 칸은 남긴다`() {
        val inviter = user()
        val friend = user()
        saveResult(inviter, WinterType.CFM)
        bingoService.start(inviter)
        testResultService.save(
            SaveWinterTestResultCommand(friend, WinterType.OPR, NOW, inviteService.issue(inviter, TOGETHER_TEST, null).code),
        )

        userDataService.deleteAllByUser(inviter)

        assertThat(bingoService.get(inviter)).isNull()
        assertThat(testResults.findByUserId(inviter)).isNull()
        assertThat(invites.findByInviterId(inviter)).isEmpty()
        assertThat(bingoService.get(friend)!!.completed.single { it.mission == TOGETHER_TEST }.partner)
            .isEqualTo(WinterBingoView.Partner(null, null))
    }

    private fun progressed() = events.stream(WinterBingoProgressedEvent::class.java).toList()

    private fun WinterBingoView.missions() = completed.map { it.mission }

    private fun saveResult(userId: Long, type: WinterType) =
        testResultService.save(SaveWinterTestResultCommand(userId, type, NOW, null))

    private fun user(prefix: String = "겨울"): Long {
        val suffix = UUID.randomUUID().toString().take(8)
        return users.saveAndFlush(User(OAuth2LoginType.KAKAO, "winter-$suffix", "$prefix$suffix")).id!!
    }

    private fun spot(): Long =
        spots.saveAndFlush(Spot(SpotType.LOCAL, name = "겨울 명소", latitude = 37.5, longitude = 127.0)).id!!

    private fun winterSpot(vararg categories: WinterCategory): Long = spot().also { spotId ->
        winterCategories.saveAllAndFlush(categories.map { SpotWinterCategory(spotId, it) })
    }

    private fun publish(userId: Long, spotId: Long): List<String> {
        val requiresBloom = winterSpotService.isBloomInputRequired(spotId)
        if (requiresBloom) {
            publishDirectly(userId, spotId)
            return missionTracker.onRecordPublished(userId, spotId)
        }
        val record = records.saveAndFlush(
            SpotRecord(spotId = spotId, userId = userId, visitedDate = TODAY, status = SpotRecordStatus.DRAFT),
        )
        photos.saveAndFlush(SpotRecordPhoto(record.id!!, "winter/${record.id}.jpg", 1))
        return recordService.publish(record.id!!, userId).completedMissions
    }

    private fun publishDirectly(userId: Long, spotId: Long) {
        records.saveAndFlush(
            SpotRecord(
                spotId = spotId,
                userId = userId,
                visitedDate = TODAY,
                status = SpotRecordStatus.PUBLISHED,
                publishedAt = Instant.now(),
            ),
        )
    }

    private fun session(userId: Long, deviceId: String) {
        sessions.saveAndFlush(
            AuthSession(
                id = UUID.randomUUID(),
                userId = userId,
                deviceId = deviceId,
                deviceName = null,
                clientType = SessionClientType.WEB,
                platform = null,
                refreshTokenHash = "hash",
                lastUsedAt = Instant.now(),
                expiresAt = Instant.now().plusSeconds(3600),
            ),
        )
    }

    private companion object {
        val TODAY: LocalDate = LocalDate.of(2026, 12, 25)
        val NOW: Instant = Instant.parse("2026-12-24T00:00:00Z")
        val BEFORE_BACKFILL: java.sql.Timestamp = java.sql.Timestamp.from(Instant.parse("2026-11-30T14:59:59Z"))
    }
}
