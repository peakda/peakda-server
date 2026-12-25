package com.peakda.server.domain.notification.application

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.notification.entity.NotificationLinkType
import com.peakda.server.domain.notification.entity.NotificationType
import com.peakda.server.domain.notification.repository.DeviceTokenRepository
import com.peakda.server.domain.notification.repository.FlowerAlertSubscriptionRepository
import com.peakda.server.domain.notification.repository.NotificationRepository
import com.peakda.server.domain.spot.application.SpotRecordPublishedEvent
import com.peakda.server.domain.spot.entity.Plant
import com.peakda.server.domain.spot.entity.PlantStatus
import com.peakda.server.domain.spot.repository.PlantRepository
import com.peakda.server.domain.user.entity.Block
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.repository.BlockRepository
import com.peakda.server.domain.user.repository.UserRepository
import com.peakda.server.infrastructure.push.PushPayload
import com.peakda.server.infrastructure.push.PushSender
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.PageRequest
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

class FlowerAlertDispatchServiceTest : IntegrationTestSupport() {
    @Autowired lateinit var plants: PlantRepository
    @Autowired lateinit var blocks: BlockRepository
    @Autowired lateinit var subscriptions: FlowerAlertSubscriptionRepository
    @Autowired lateinit var notifications: NotificationRepository
    @Autowired lateinit var deviceTokens: DeviceTokenRepository
    @Autowired lateinit var users: UserRepository
    @Autowired lateinit var transactionManager: PlatformTransactionManager
    @Autowired lateinit var jdbc: JdbcTemplate

    private val pushSender = mock(PushSender::class.java)
    private val userIds = mutableListOf<Long>()
    private val plantIds = mutableListOf<Long>()

    private var author = 0L
    private var cherry = 0L
    private var maple = 0L
    private var unmapped = 0L

    @BeforeEach
    fun setUp() {
        author = user("작성자")
        cherry = plant("FA 벚꽃", CollectionFlower.CHERRY)
        maple = plant("FA 단풍", CollectionFlower.MAPLE)
        unmapped = plant("FA 미연결", null)
    }

    @AfterEach
    fun tearDown() {
        if (userIds.isEmpty()) return
        val ids = userIds.joinToString(",")
        jdbc.update("DELETE FROM notifications WHERE recipient_id IN ($ids)")
        jdbc.update("DELETE FROM flower_alert_subscriptions WHERE user_id IN ($ids)")
        jdbc.update("DELETE FROM device_tokens WHERE user_id IN ($ids)")
        jdbc.update("DELETE FROM user_blocks WHERE blocker_id IN ($ids) OR blocked_id IN ($ids)")
        jdbc.update("DELETE FROM users WHERE id IN ($ids)")
        if (plantIds.isNotEmpty()) jdbc.update("DELETE FROM plants WHERE id IN (${plantIds.joinToString(",")})")
    }

    @Test
    fun `최근 방문 기록이 게시되면 그 꽃 구독자에게 기록으로 가는 알림을 보낸다`() {
        val subscriber = subscribed("구독자", CollectionFlower.CHERRY)
        val withDevice = subscribed("기기있음", CollectionFlower.CHERRY)
        TransactionTemplate(transactionManager).executeWithoutResult {
            deviceTokens.upsert(withDevice, "flower-alert-token", "ANDROID", null)
        }
        val otherFlower = subscribed("다른꽃", CollectionFlower.TULIP)
        val blocker = subscribed("차단함", CollectionFlower.CHERRY)
        blocks.saveAndFlush(Block(blocker, author))
        subscribe(author, CollectionFlower.CHERRY.name)

        val sent = service(TODAY).dispatch(event(TODAY.minusDays(2), cherry, unmapped))

        assertThat(sent).isEqualTo(2)
        assertThat(flowerNotifications(subscriber)).singleElement().satisfies({
            assertThat(it.title).isEqualTo("벚꽃이 피기 시작했어요 🌸")
            assertThat(it.body).isEqualTo("이번 시즌 첫 벚꽃 기록이 올라왔어요. 지금 보러 가볼까요?")
            assertThat(it.linkType).isEqualTo(NotificationLinkType.INTERNAL)
            assertThat(it.targetId).isEqualTo(RECORD_ID)
        })
        assertThat(flowerNotifications(withDevice)).hasSize(1)
        listOf(otherFlower, blocker, author).forEach { assertThat(flowerNotifications(it)).isEmpty() }

        val payload = ArgumentCaptor.forClass(PushPayload::class.java)
        verify(pushSender).send(org.mockito.ArgumentMatchers.anyList(), payload.capture() ?: DUMMY_PAYLOAD)
        assertThat(payload.value.type).isEqualTo(NotificationType.FLOWER)
        assertThat(payload.value.targetId).isEqualTo(RECORD_ID)
    }

    @Test
    fun `정지된 구독자에게는 알림을 만들지 않는다`() {
        val suspended = subscribed("정지됨", CollectionFlower.CHERRY)
        jdbc.update("UPDATE users SET status = 'SUSPENDED' WHERE id = ?", suspended)
        val active = subscribed("활성", CollectionFlower.CHERRY)

        assertThat(service(TODAY).dispatch(event(TODAY, cherry))).isEqualTo(1)

        assertThat(flowerNotifications(suspended)).isEmpty()
        assertThat(flowerNotifications(active)).hasSize(1)
    }

    @Test
    fun `한 번 받은 구독자는 180일 동안 다시 받지 않고 그 뒤에는 다시 받는다`() {
        val subscriber = subscribed("재알림", CollectionFlower.CHERRY)

        assertThat(service(TODAY).dispatch(event(TODAY, cherry))).isEqualTo(1)
        assertThat(service(TODAY.plusDays(179)).dispatch(event(TODAY.plusDays(179), cherry))).isZero()
        assertThat(service(TODAY.plusDays(181)).dispatch(event(TODAY.plusDays(181), cherry))).isEqualTo(1)

        assertThat(flowerNotifications(subscriber)).hasSize(2)
    }

    @Test
    fun `기록에 꽃이 여러 개면 꽃마다 구독자에게 보낸다`() {
        val both = subscribed("둘다", CollectionFlower.CHERRY)
        subscribe(both, CollectionFlower.MAPLE.name)

        assertThat(service(TODAY).dispatch(event(TODAY, cherry, maple))).isEqualTo(2)

        assertThat(flowerNotifications(both).map { it.title })
            .containsExactlyInAnyOrder("벚꽃이 피기 시작했어요 🌸", "단풍이 피기 시작했어요 🌸")
    }

    @Test
    fun `방문일이 일주일보다 오래됐거나 도감 꽃이 없으면 보내지 않고 구독도 그대로 둔다`() {
        val subscriber = subscribed("오래됨", CollectionFlower.CHERRY)

        assertThat(service(TODAY).dispatch(event(TODAY.minusDays(8), cherry))).isZero()
        assertThat(service(TODAY).dispatch(event(TODAY, unmapped))).isZero()
        assertThat(service(TODAY).dispatch(event(TODAY.minusDays(7), cherry))).isEqualTo(1)

        assertThat(flowerNotifications(subscriber)).hasSize(1)
    }

    private fun service(today: LocalDate) = FlowerAlertDispatchService(
        plants, blocks, users, subscriptions, notifications, deviceTokens, pushSender, transactionManager,
        Clock.fixed(today.atTime(12, 0).atZone(KST).toInstant(), KST),
    )

    private fun event(visitedDate: LocalDate, vararg plantIds: Long) =
        SpotRecordPublishedEvent(RECORD_ID, author, visitedDate, plantIds.toList())

    private fun flowerNotifications(userId: Long) =
        notifications.findByRecipientIdOrderByCreatedAtDesc(userId, PageRequest.of(0, 10)).content
            .filter { it.type == NotificationType.FLOWER }

    private fun subscribed(nickname: String, flower: CollectionFlower): Long =
        user(nickname).also { subscribe(it, flower.name) }

    private fun subscribe(userId: Long, flower: String) {
        TransactionTemplate(transactionManager).executeWithoutResult { subscriptions.insertIfAbsent(userId, flower) }
    }

    private fun user(nickname: String): Long =
        requireNotNull(users.saveAndFlush(User(OAuth2LoginType.KAKAO, "flower-alert-$nickname", nickname)).id).also(userIds::add)

    private fun plant(name: String, flower: CollectionFlower?): Long =
        requireNotNull(plants.saveAndFlush(Plant(name, status = PlantStatus.ACTIVE, collectionFlower = flower)).id).also(plantIds::add)

    companion object {
        private const val RECORD_ID = 9001L
        private val KST: ZoneId = ZoneId.of("Asia/Seoul")
        private val TODAY: LocalDate = LocalDate.of(2026, 4, 1)
        private val DUMMY_PAYLOAD = PushPayload("", "", NotificationLinkType.INTERNAL, null, null, 0L, NotificationType.FLOWER)
    }
}
