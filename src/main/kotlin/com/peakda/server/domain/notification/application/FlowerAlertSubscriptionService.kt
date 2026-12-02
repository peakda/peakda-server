package com.peakda.server.domain.notification.application

import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.notification.repository.FlowerAlertSubscriptionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** 꽃 단위 소식 알림 구독. 같은 요청을 다시 보내도 결과가 같다(멱등). */
@Service
class FlowerAlertSubscriptionService(
    private val repository: FlowerAlertSubscriptionRepository,
) {

    /** 구독한 꽃을 도감 순서로 돌려준다. */
    @Transactional(readOnly = true)
    fun subscribedFlowers(userId: Long): List<CollectionFlower> =
        repository.findFlowersByUserId(userId).sorted()

    @Transactional(readOnly = true)
    fun isSubscribed(userId: Long?, flower: CollectionFlower): Boolean =
        userId != null && repository.existsByUserIdAndFlower(userId, flower)

    @Transactional
    fun subscribe(userId: Long, flower: CollectionFlower) {
        repository.insertIfAbsent(userId, flower.name)
    }

    @Transactional
    fun unsubscribe(userId: Long, flower: CollectionFlower) {
        repository.deleteByUserIdAndFlower(userId, flower)
    }

    @Transactional
    fun deleteAllByUser(userId: Long) {
        repository.deleteAllByUserId(userId)
    }
}
