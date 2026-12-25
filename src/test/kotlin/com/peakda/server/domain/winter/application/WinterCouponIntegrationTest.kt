package com.peakda.server.domain.winter.application

import com.peakda.server.common.exception.BusinessException
import com.peakda.server.common.exception.ErrorCode
import com.peakda.server.common.image.ImageResizer
import com.peakda.server.common.storage.PrivateObjectStorage
import com.peakda.server.common.storage.StorageException
import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.admin.application.AdminAuditRecorder
import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.notification.application.NotificationPublisher
import com.peakda.server.domain.notification.application.NotificationService
import com.peakda.server.domain.notification.entity.NotificationType
import com.peakda.server.domain.notification.repository.NotificationRepository
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.repository.UserRepository
import com.peakda.server.domain.winter.entity.WinterBingoCompletion
import com.peakda.server.domain.winter.entity.WinterCouponReviewStatus
import com.peakda.server.domain.winter.entity.WinterCouponReviewStatus.CHECKING
import com.peakda.server.domain.winter.entity.WinterCouponReviewStatus.CONFIRMED
import com.peakda.server.domain.winter.entity.WinterCouponReviewStatus.EXCLUDED
import com.peakda.server.domain.winter.entity.WinterMission
import com.peakda.server.domain.winter.entity.WinterNotificationKind
import com.peakda.server.domain.winter.repository.WinterBingoBoardRepository
import com.peakda.server.domain.winter.repository.WinterBingoCompletionRepository
import com.peakda.server.domain.winter.repository.WinterCaptureDeletionRepository
import com.peakda.server.domain.winter.repository.WinterCouponEntryRepository
import com.peakda.server.domain.winter.repository.WinterEventStateRepository
import com.peakda.server.domain.winter.repository.WinterNextEventConsentRepository
import com.peakda.server.domain.winter.repository.WinterNotificationDispatchRepository
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockingDetails
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.Pageable
import org.springframework.mock.web.MockMultipartFile
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.annotation.Transactional
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.UUID
import javax.imageio.ImageIO

@Transactional
class WinterCouponIntegrationTest : IntegrationTestSupport() {

    @Autowired lateinit var entries: WinterCouponEntryRepository
    @Autowired lateinit var states: WinterEventStateRepository
    @Autowired lateinit var boards: WinterBingoBoardRepository
    @Autowired lateinit var completions: WinterBingoCompletionRepository
    @Autowired lateinit var captureDeletions: WinterCaptureDeletionRepository
    @Autowired lateinit var consents: WinterNextEventConsentRepository
    @Autowired lateinit var dispatches: WinterNotificationDispatchRepository
    @Autowired lateinit var notifications: NotificationRepository
    @Autowired lateinit var notificationService: NotificationService
    @Autowired lateinit var notificationPublisher: NotificationPublisher
    @Autowired lateinit var userDataService: WinterUserDataService
    @Autowired lateinit var users: UserRepository
    @Autowired lateinit var imageResizer: ImageResizer
    @Autowired lateinit var textService: WinterTextService
    @Autowired lateinit var winterNotifications: WinterNotifications
    @Autowired lateinit var audits: AdminAuditRecorder
    @Autowired lateinit var transactionManager: PlatformTransactionManager
    @Autowired lateinit var entityManager: EntityManager

    private val clock = MovableClock(BEFORE_END)
    private val properties = WinterEventProperties()
    private val storage = mock(PrivateObjectStorage::class.java).also { `when`(it.available).thenReturn(true) }

    private val coupons by lazy {
        WinterCouponService(
            entries, states, completions, captureDeletions, consents, textService, storage, imageResizer, properties,
            transactionManager, clock,
        )
    }
    private val admin by lazy { WinterCouponAdminService(entries, states, users, storage, audits, properties, clock) }
    private val cleanup by lazy {
        WinterCouponCleanupService(entries, states, captureDeletions, storage, properties, transactionManager, clock)
    }
    private val dispatcher by lazy {
        WinterNotificationDispatchService(
            states, dispatches, boards, completions, entries, users, notificationService, notificationPublisher,
            winterNotifications, properties, transactionManager, clock,
        )
    }

    @Test
    fun `아홉 칸을 채운 사람만 응모하고 번호는 가려서 돌려준다`() {
        val incomplete = user()
        fails(ErrorCode.WINTER_COUPON_BINGO_INCOMPLETE) { submit(incomplete) }

        val view = submit(allClearUser(), instagramId = " @peakda.friend ")

        assertThat(view.instagramId).isEqualTo("peakda.friend")
        assertThat(view.maskedPhone).isEqualTo("010-****-5678")
        assertThat(view.status).isEqualTo(WinterCouponStatus.CHECKING)
        assertThat(view.entryEditable).isTrue()
        assertThat(uploadedKeys()).hasSize(1)
        assertThat(captureDeletions.findAll().map { it.objectKey }).doesNotContainAnyElementsOf(uploadedKeys())
    }

    @Test
    fun `형식이 틀리거나 첫 응모에 빠진 값이 있으면 거절한다`() {
        val user = allClearUser()

        listOf("", "예림", "a-b", "a".repeat(31)).forEach { fails(ErrorCode.WINTER_COUPON_ENTRY_INVALID) { submit(user, instagramId = it) } }
        listOf(null, "", "010-1234-567", "011-1234-5678").forEach { fails(ErrorCode.WINTER_COUPON_ENTRY_INVALID) { submit(user, phone = it) } }
        fails(ErrorCode.WINTER_COUPON_ENTRY_INVALID) { submit(user, consentVersion = " ") }
        fails(ErrorCode.WINTER_COUPON_ENTRY_INVALID) { submit(user, capture = null) }
        fails(ErrorCode.INVALID_IMAGE_FORMAT) { submit(user, capture = file("이미지 아님".toByteArray())) }
        fails(ErrorCode.IMAGE_SIZE_EXCEEDED) { submit(user, capture = file(ByteArray(10 * 1024 * 1024 + 1))) }
        `when`(storage.available).thenReturn(false)
        fails(ErrorCode.WINTER_COUPON_UNAVAILABLE) { submit(user) }
        assertThat(uploadedKeys()).isEmpty()
        assertThat(entries.findByUserId(user)).isNull()
    }

    @Test
    fun `번호와 캡처를 빼고 고치면 유지하고, 확인한 내용이 바뀔 때만 다시 확인받는다`() {
        val user = allClearUser()
        submit(user)
        review(user, CONFIRMED)

        assertThat(submit(user, phone = "01099998888", capture = null).status).isEqualTo(WinterCouponStatus.CONFIRMED)
        assertThat(coupons.get(user)!!.maskedPhone).isEqualTo("010-****-8888")
        assertThat(submit(user, phone = null, capture = null, instagramId = "other").status).isEqualTo(WinterCouponStatus.CHECKING)

        review(user, CONFIRMED)
        assertThat(submit(user, phone = null, instagramId = "other").status).isEqualTo(WinterCouponStatus.CHECKING)
        assertThat(uploadedKeys()).hasSize(2)
        assertThat(captureDeletions.findAll().map { it.objectKey }).contains(uploadedKeys().first()).doesNotContain(uploadedKeys().last())
        assertThat(entries.findByUserId(user)!!.phone).isEqualTo("01099998888")
    }

    @Test
    fun `마감 뒤에는 응모와 수정을 막는다`() {
        val user = allClearUser()
        submit(user)
        clock.now = properties.endsAt

        fails(ErrorCode.WINTER_EVENT_ENDED) { submit(user) }
        fails(ErrorCode.WINTER_COUPON_NOT_EDITABLE) { coupons.changePhone(user, "01011112222") }
        assertThat(coupons.get(user)!!.entryEditable).isFalse()
        assertThat(coupons.get(user)!!.phoneEditable).isFalse()
    }

    @Test
    fun `관리자가 본 뒤에 바뀐 응모는 확인 처리하지 않는다`() {
        val user = allClearUser()
        val seen = submit(user).submittedAt
        clock.now = clock.now.plusSeconds(1)
        submit(user, instagramId = "changed")

        fails(ErrorCode.WINTER_COUPON_ENTRY_CHANGED) { admin.review(ADMIN_ID, entryId(user), CONFIRMED, seen) }
        assertThat(entries.findByUserId(user)!!.reviewStatus).isEqualTo(CHECKING)
    }

    @Test
    fun `마감 뒤 모두 확인해야 뽑을 수 있고, 제외한 자리만 다시 채운다`() {
        val all = List(5) { allClearUser().also(::submit) }
        all.take(4).forEach { review(it, CONFIRMED) }
        fails(ErrorCode.WINTER_COUPON_DRAW_NOT_READY) { admin.draw(ADMIN_ID, 2) }
        clock.now = properties.endsAt
        fails(ErrorCode.WINTER_COUPON_DRAW_NOT_READY) { admin.draw(ADMIN_ID, 2) }
        review(all.last(), EXCLUDED)
        fails(ErrorCode.WINTER_COUPON_DRAW_NOT_READY) { admin.announce(ADMIN_ID) }

        assertThat(admin.draw(ADMIN_ID, 2).winnerCount).isEqualTo(2)
        val first = winners()
        assertThat(first).doesNotContain(all.last())
        assertThat(all.map { coupons.get(it)!!.status }).doesNotContain(WinterCouponStatus.WON, WinterCouponStatus.LOST)

        review(first.first(), EXCLUDED)
        admin.draw(ADMIN_ID, 2)
        assertThat(winners()).hasSize(2).contains(first.last()).doesNotContain(first.first())
        assertThat(admin.draw(ADMIN_ID, 10).winnerCount).isEqualTo(3)
        fails(ErrorCode.WINTER_COUPON_DRAW_NOT_READY) { admin.draw(ADMIN_ID, 1) }
    }

    @Test
    fun `발표하면 결과를 공개하고 당첨자는 쿠폰을 받기 전까지 번호를 바꾼다`() {
        val (winner, loser) = announcedPair()

        assertThat(coupons.get(winner)!!.status).isEqualTo(WinterCouponStatus.WON)
        assertThat(coupons.get(loser)!!.status).isEqualTo(WinterCouponStatus.LOST)
        fails(ErrorCode.WINTER_COUPON_ALREADY_ANNOUNCED) { review(loser, EXCLUDED) }
        fails(ErrorCode.WINTER_COUPON_ALREADY_ANNOUNCED) { admin.draw(ADMIN_ID, 2) }
        fails(ErrorCode.WINTER_COUPON_ALREADY_ANNOUNCED) { admin.announce(ADMIN_ID) }
        fails(ErrorCode.WINTER_COUPON_NOT_EDITABLE) { coupons.changePhone(loser, "01011112222") }
        assertThat(coupons.changePhone(winner, "01011112222").maskedPhone).isEqualTo("010-****-2222")

        fails(ErrorCode.WINTER_COUPON_NOT_WINNER) { admin.markCouponSent(ADMIN_ID, entryId(loser), true) }
        assertThat(admin.markCouponSent(ADMIN_ID, entryId(winner), true).phone).isEqualTo("01011112222")
        fails(ErrorCode.WINTER_COUPON_NOT_EDITABLE) { coupons.changePhone(winner, "01033334444") }
        admin.markCouponSent(ADMIN_ID, entryId(winner), false)
        assertThat(coupons.get(winner)!!.phoneEditable).isTrue()

        val phones = admin.list(WinterCouponEntryFilter.ALL, Pageable.unpaged()).content.associate { it.userId to it.phone }
        assertThat(phones[winner]).isEqualTo("01011112222")
        assertThat(phones[loser]).isEqualTo("010-****-5678")
    }

    @Test
    fun `발표 후 보관 기간이 지나면 개인정보와 캡처를 지우고 결과는 남긴다`() {
        val (winner, loser) = announcedPair()
        assertThat(admin.overview().purgeAt).isEqualTo(clock.now.plus(Duration.ofDays(29)))
        clock.now = clock.now.plus(Duration.ofDays(29)).minusSeconds(1)
        assertThat(cleanup.hasWork()).isFalse()
        clock.now = clock.now.plusSeconds(1)
        assertThat(cleanup.hasWork()).isTrue()

        doThrow(StorageException(ErrorCode.STORAGE_DELETE_FAILED)).`when`(storage).delete(uploadedKeys().first())
        cleanup.cleanUp()

        listOf(winner, loser).forEach { user ->
            val entry = entries.findByUserId(user)!!
            assertThat(listOf(entry.instagramId, entry.phone, entry.captureKey)).containsOnlyNulls()
        }
        assertThat(coupons.get(winner)!!.status).isEqualTo(WinterCouponStatus.WON)
        assertThat(coupons.get(winner)!!.phoneEditable).isFalse()
        assertThat(captureDeletions.findAll().map { it.objectKey }).containsExactly(uploadedKeys().first())
    }

    @Test
    fun `동의 문구를 고치면 새 버전으로 받고 없는 버전은 거절한다`() {
        val (before, after) = List(2) { allClearUser() }
        submit(before, consentVersion = "v1")

        val changed = textService.saveConsent(ADMIN_ID, " 동의 (필수) ", "수집 항목: 아이디\r\n보관 기간: 30일")

        assertThat(changed.label).isEqualTo("v2")
        assertThat(changed.body).isEqualTo("수집 항목: 아이디\n보관 기간: 30일")
        assertThat(textService.saveConsent(ADMIN_ID, changed.title, changed.body).version).isEqualTo(2)
        listOf("v3", "v0", "2", "").forEach { version ->
            fails(ErrorCode.WINTER_COUPON_ENTRY_INVALID) { submit(after, consentVersion = version) }
        }
        submit(after, consentVersion = textService.currentConsent().label)
        assertThat(entries.findByUserId(before)!!.consentVersion).isEqualTo("v1")
        assertThat(entries.findByUserId(after)!!.consentVersion).isEqualTo("v2")
    }

    @Test
    fun `탈퇴하면 응모를 지우고 캡처를 삭제 대상으로 남긴다`() {
        val user = allClearUser()
        submit(user)
        coupons.changeNextEventConsent(user, true, "v1")

        userDataService.deleteAllByUser(user)
        entityManager.flush()

        assertThat(entries.findByUserId(user)).isNull()
        assertThat(consents.findById(user)).isEmpty
        assertThat(captureDeletions.findAll().map { it.objectKey }).containsAll(uploadedKeys())
    }

    @Test
    fun `마감 안내는 응모하지 않은 참가자에게 한 번만 보내고 채운 칸에 따라 나눈다`() {
        val playing = user().also { boards.insertIfAbsent(it, BEFORE_END) }
        val cleared = allClearUser()
        val applied = allClearUser().also(::submit)
        val outsider = user()
        assertThat(dispatcher.hasPending()).isFalse()
        clock.now = properties.remindAt

        assertThat(dispatcher.hasPending()).isTrue()
        dispatcher.dispatchPending()

        assertThat(linksOf(playing)).containsExactly("/winter/bingo")
        assertThat(linksOf(cleared)).containsExactly("/winter/coupon")
        assertThat(notifications.findAll().single { it.recipientId == playing }.body).contains("2월 28일")
        assertThat(linksOf(applied) + linksOf(outsider)).isEmpty()
        assertThat(dispatcher.hasPending()).isFalse()
        assertThat(dispatches.insertIfAbsent(WinterNotificationKind.DEADLINE_REMINDER, listOf(playing, outsider)))
            .containsExactly(outsider)
    }

    @Test
    fun `마감이 지난 뒤에는 마감 안내를 보내지 않는다`() {
        clock.now = properties.endsAt

        assertThat(dispatcher.hasPending()).isFalse()
    }

    @Test
    fun `발표하면 응모자 모두에게 결과 화면으로 가는 알림을 보낸다`() {
        val (winner, loser) = announcedPair()

        dispatcher.dispatchPending()

        assertThat(linksOf(winner)).containsExactly("/winter/coupon/result")
        assertThat(linksOf(loser)).containsExactly("/winter/coupon/result")
        assertThat(dispatcher.hasPending()).isFalse()
    }

    private fun announcedPair(): Pair<Long, Long> {
        val pair = List(2) { allClearUser().also(::submit) }.onEach { review(it, CONFIRMED) }
        clock.now = properties.endsAt
        admin.draw(ADMIN_ID, 1)
        admin.announce(ADMIN_ID)
        val winner = winners().single()
        return winner to pair.single { it != winner }
    }

    private fun submit(
        userId: Long,
        instagramId: String = "peakda.friend",
        phone: String? = "010-1234-5678",
        consentVersion: String = "v1",
        capture: MockMultipartFile? = file(PNG),
    ) = coupons.submit(SubmitWinterCouponCommand(userId, instagramId, phone, consentVersion, capture))

    private fun review(userId: Long, status: WinterCouponReviewStatus) =
        admin.review(ADMIN_ID, entryId(userId), status, entries.findByUserId(userId)!!.submittedAt)

    private fun winners() = entries.findAll().filter { it.winner }.map { it.userId }

    private fun entryId(userId: Long) = entries.findByUserId(userId)!!.id!!

    private fun linksOf(userId: Long) =
        notifications.findAll().filter { it.recipientId == userId && it.type == NotificationType.WINTER }.map { it.linkUrl }

    private fun uploadedKeys() =
        mockingDetails(storage).invocations.filter { it.method.name == "upload" }.map { it.arguments[0] as String }

    private fun fails(code: ErrorCode, action: () -> Unit) {
        assertThatThrownBy(action).isInstanceOfSatisfying(BusinessException::class.java) { assertThat(it.errorCode).isEqualTo(code) }
    }

    private fun user(): Long {
        val suffix = UUID.randomUUID().toString().take(8)
        return users.saveAndFlush(User(OAuth2LoginType.KAKAO, "coupon-$suffix", "응모$suffix")).id!!
    }

    private fun allClearUser(): Long = user().also { userId ->
        boards.insertIfAbsent(userId, BEFORE_END)
        completions.saveAllAndFlush(WinterMission.entries.map { WinterBingoCompletion(userId, it, BEFORE_END) })
    }

    private fun file(bytes: ByteArray) = MockMultipartFile("capture", "capture.png", "image/png", bytes)

    private class MovableClock(var now: Instant) : Clock() {
        override fun instant(): Instant = now
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
    }

    private companion object {
        const val ADMIN_ID = 1L
        val BEFORE_END: Instant = Instant.parse("2027-01-10T03:00:00Z")
        val PNG: ByteArray = ByteArrayOutputStream().also {
            ImageIO.write(BufferedImage(40, 60, BufferedImage.TYPE_INT_RGB), "png", it)
        }.toByteArray()
    }
}
