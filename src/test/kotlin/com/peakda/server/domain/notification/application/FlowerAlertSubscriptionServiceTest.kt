package com.peakda.server.domain.notification.application

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.repository.UserRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.annotation.Transactional

@Transactional
class FlowerAlertSubscriptionServiceTest : IntegrationTestSupport() {

    @Autowired lateinit var service: FlowerAlertSubscriptionService
    @Autowired lateinit var users: UserRepository

    @Test
    fun `구독과 해제는 멱등하고 목록은 도감 순서다`() {
        val userId = saveUser("FA1")

        service.subscribe(userId, CollectionFlower.CAMELLIA)
        service.subscribe(userId, CollectionFlower.SUNFLOWER)
        service.subscribe(userId, CollectionFlower.CAMELLIA)

        assertThat(service.subscribedFlowers(userId)).containsExactly(CollectionFlower.SUNFLOWER, CollectionFlower.CAMELLIA)
        assertThat(service.isSubscribed(userId, CollectionFlower.SUNFLOWER)).isTrue()

        service.unsubscribe(userId, CollectionFlower.SUNFLOWER)
        service.unsubscribe(userId, CollectionFlower.SUNFLOWER)
        service.unsubscribe(userId, CollectionFlower.TULIP)

        assertThat(service.subscribedFlowers(userId)).containsExactly(CollectionFlower.CAMELLIA)
        assertThat(service.isSubscribed(userId, CollectionFlower.SUNFLOWER)).isFalse()
    }

    @Test
    fun `비로그인은 구독하지 않은 것으로 본다`() {
        assertThat(service.isSubscribed(null, CollectionFlower.CHERRY)).isFalse()
    }

    @Test
    fun `탈퇴 정리는 그 사용자의 구독만 지운다`() {
        val leaving = saveUser("FA2탈퇴")
        val staying = saveUser("FA2유지")
        service.subscribe(leaving, CollectionFlower.CHERRY)
        service.subscribe(staying, CollectionFlower.CHERRY)

        service.deleteAllByUser(leaving)

        assertThat(service.subscribedFlowers(leaving)).isEmpty()
        assertThat(service.subscribedFlowers(staying)).containsExactly(CollectionFlower.CHERRY)
    }

    private fun saveUser(nickname: String): Long =
        users.saveAndFlush(User(OAuth2LoginType.KAKAO, "fa-$nickname", nickname)).id!!
}
