package com.peakda.server.domain.winter.application

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.repository.UserRepository
import com.peakda.server.domain.winter.entity.WinterMission
import com.peakda.server.domain.winter.entity.WinterType
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import java.time.Instant
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** 실제 커밋으로 잠금을 확인하므로 만든 사용자의 자료를 직접 지운다. */
class WinterTogetherConcurrencyTest : IntegrationTestSupport() {

    @Autowired lateinit var testResultService: WinterTestResultService
    @Autowired lateinit var bingoService: WinterBingoService
    @Autowired lateinit var inviteService: WinterInviteService
    @Autowired lateinit var userDataService: WinterUserDataService
    @Autowired lateinit var users: UserRepository

    private val createdUsers = mutableListOf<Long>()

    @AfterEach
    fun cleanUp() {
        createdUsers.forEach(userDataService::deleteAllByUser)
        users.deleteAllById(createdUsers)
    }

    @Test
    fun `여러 친구가 동시에 완료해도 한 명만 인정한다`() {
        val inviter = userWithResult()
        val friends = List(6) { userWithResult() }
        bingoService.start(inviter)
        val code = inviteService.issue(inviter, WinterMission.TOGETHER_TEST, null).code

        val completed = runTogether(friends.map { friend -> { inviteService.accept(code, friend).togetherCompleted } })

        assertThat(completed.count { it }).isEqualTo(1)
        assertThat(friends.count { friend -> bingoService.get(friend)?.completed.orEmpty().any { it.mission == WinterMission.TOGETHER_TEST } })
            .isEqualTo(1)
    }

    @Test
    fun `서로 초대한 두 사람이 동시에 수락해도 교착 없이 함께 완료한다`() {
        repeat(5) {
            val (a, b) = List(2) { userWithResult().also(bingoService::start) }
            val codeOfA = inviteService.issue(a, WinterMission.TOGETHER_TEST, null).code
            val codeOfB = inviteService.issue(b, WinterMission.TOGETHER_TEST, null).code

            runTogether(listOf({ inviteService.accept(codeOfA, b) }, { inviteService.accept(codeOfB, a) }))

            listOf(a, b).forEach { user ->
                assertThat(bingoService.get(user)!!.completed.map { it.mission }).contains(WinterMission.TOGETHER_TEST)
            }
        }
    }

    private fun <T> runTogether(tasks: List<() -> T>): List<T> {
        val executor = Executors.newFixedThreadPool(tasks.size)
        val start = CountDownLatch(1)
        try {
            val futures = tasks.map { task -> executor.submit<T> { start.await(); task() } }
            start.countDown()
            return futures.map { it.get(20, TimeUnit.SECONDS) }
        } finally {
            executor.shutdownNow()
        }
    }

    private fun userWithResult(): Long {
        val suffix = UUID.randomUUID().toString().take(8)
        val id = users.saveAndFlush(User(OAuth2LoginType.KAKAO, "winter-c-$suffix", "동시$suffix")).id!!
        createdUsers += id
        testResultService.save(SaveWinterTestResultCommand(id, WinterType.CFM, Instant.parse("2026-12-24T00:00:00Z"), null))
        return id
    }
}
