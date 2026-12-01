package com.peakda.server.domain.location.repository

import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.location.entity.LocationAccessChannel
import com.peakda.server.domain.location.entity.LocationServiceType
import com.peakda.server.domain.location.entity.LocationUsageLog
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * 선택 조건 조회가 PostgreSQL 에서 실제로 도는지와 조건 조합의 결과를 확인한다.
 * 파라미터 타입 추론 실패(SQLState 42P18) 같은 문제는 H2 나 목으로는 드러나지 않는다.
 */
class LocationUsageLogRepositoryTest : IntegrationTestSupport() {

    @Autowired
    lateinit var repository: LocationUsageLogRepository

    private val pageable = PageRequest.of(0, 20)

    @BeforeEach
    fun cleanUp() {
        repository.deleteAll()
    }

    @Test
    @Transactional
    fun `조건이 없으면 전체를 최신순으로 조회한다`() {
        repository.saveAllAndFlush(
            listOf(
                usageLog(userId = 1L, service = LocationServiceType.BLOOM_MAP, usedAt = FIRST),
                usageLog(userId = 2L, service = LocationServiceType.SPOT_MATCH, usedAt = SECOND),
            ),
        )

        val result = repository.search(null, null, null, null, pageable)

        assertThat(result.content).hasSize(2)
        assertThat(result.content.map { it.userId }).containsExactly(2L, 1L)
    }

    @Test
    @Transactional
    fun `제공서비스로 좁혀 조회한다`() {
        repository.saveAllAndFlush(
            listOf(
                usageLog(userId = 1L, service = LocationServiceType.BLOOM_MAP, usedAt = FIRST),
                usageLog(userId = 2L, service = LocationServiceType.SPOT_MATCH, usedAt = SECOND),
            ),
        )

        val result = repository.search(null, LocationServiceType.SPOT_MATCH, null, null, pageable)

        assertThat(result.content).singleElement()
            .satisfies({ assertThat(it.userId).isEqualTo(2L) })
    }

    @Test
    @Transactional
    fun `이용일시 구간으로 좁혀 조회한다`() {
        repository.saveAllAndFlush(
            listOf(
                usageLog(userId = 1L, service = LocationServiceType.BLOOM_MAP, usedAt = FIRST),
                usageLog(userId = 2L, service = LocationServiceType.BLOOM_MAP, usedAt = SECOND),
                usageLog(userId = 3L, service = LocationServiceType.BLOOM_MAP, usedAt = THIRD),
            ),
        )

        val result = repository.search(null, null, SECOND, SECOND, pageable)

        assertThat(result.content).singleElement()
            .satisfies({ assertThat(it.userId).isEqualTo(2L) })
    }

    @Test
    @Transactional
    fun `시작 일시만 지정해도 종료 조건 없이 조회한다`() {
        repository.saveAllAndFlush(
            listOf(
                usageLog(userId = 1L, service = LocationServiceType.BLOOM_MAP, usedAt = FIRST),
                usageLog(userId = 2L, service = LocationServiceType.BLOOM_MAP, usedAt = THIRD),
            ),
        )

        val result = repository.search(null, null, SECOND, null, pageable)

        assertThat(result.content).singleElement()
            .satisfies({ assertThat(it.userId).isEqualTo(2L) })
    }

    @Test
    @Transactional
    fun `대상 사용자와 제공서비스를 함께 걸어 조회한다`() {
        repository.saveAllAndFlush(
            listOf(
                usageLog(userId = 1L, service = LocationServiceType.BLOOM_MAP, usedAt = FIRST),
                usageLog(userId = 1L, service = LocationServiceType.SPOT_MATCH, usedAt = SECOND),
                usageLog(userId = 2L, service = LocationServiceType.BLOOM_MAP, usedAt = THIRD),
            ),
        )

        val result = repository.search(
            listOf(1L),
            LocationServiceType.BLOOM_MAP,
            null,
            null,
            pageable,
        )

        assertThat(result.content).singleElement().satisfies({
            assertThat(it.userId).isEqualTo(1L)
            assertThat(it.service).isEqualTo(LocationServiceType.BLOOM_MAP)
        })
    }

    @Test
    @Transactional
    fun `대상 사용자 제공서비스 기간 양끝의 모든 조합이 조건별 AND 결과와 같다`() {
        repository.saveAllAndFlush(
            listOf(
                usageLog(userId = 1L, service = LocationServiceType.BLOOM_MAP, usedAt = FIRST),
                usageLog(userId = 1L, service = LocationServiceType.BLOOM_MAP, usedAt = SECOND),
                usageLog(userId = 1L, service = LocationServiceType.SPOT_MATCH, usedAt = SECOND),
                usageLog(userId = 2L, service = LocationServiceType.BLOOM_MAP, usedAt = THIRD),
                usageLog(userId = 3L, service = LocationServiceType.BLOOM_MAP, usedAt = SECOND),
                usageLog(userId = 1L, service = LocationServiceType.BLOOM_MAP, usedAt = THIRD),
            ),
        )
        val all = repository.findAll()

        for (userIds in listOf(null, listOf(1L, 2L))) {
            for (service in listOf(null, LocationServiceType.BLOOM_MAP)) {
                for (from in listOf(null, SECOND)) {
                    for (to in listOf(null, SECOND, THIRD)) {
                        val expected = all
                            .filter { userIds == null || it.userId in userIds }
                            .filter { service == null || it.service == service }
                            .filter { from == null || !it.usedAt.isBefore(from) }
                            .filter { to == null || !it.usedAt.isAfter(to) }
                            .mapNotNull { it.id }
                            .sortedDescending()
                        val combination = "users=$userIds, service=$service, from=$from, to=$to"

                        val unpaged = repository.search(userIds, service, from, to, Pageable.unpaged())
                        val firstPage = repository.search(userIds, service, from, to, PageRequest.of(0, 2))

                        assertThat(unpaged.content.map { it.id }).describedAs(combination).isEqualTo(expected)
                        assertThat(firstPage.content.map { it.id }).describedAs(combination).isEqualTo(expected.take(2))
                        assertThat(firstPage.totalElements).describedAs(combination).isEqualTo(expected.size.toLong())
                    }
                }
            }
        }
    }

    @Test
    @Transactional
    fun `대상 사용자 조건이 빈 컬렉션이면 빈 결과를 준다`() {
        repository.saveAllAndFlush(listOf(usageLog(userId = 1L, service = LocationServiceType.BLOOM_MAP, usedAt = FIRST)))

        val result = repository.search(emptyList(), null, null, null, pageable)

        assertThat(result.content).isEmpty()
        assertThat(result.totalElements).isZero()
    }

    private fun usageLog(
        userId: Long,
        service: LocationServiceType,
        usedAt: Instant,
        channel: LocationAccessChannel = LocationAccessChannel.ANDROID,
    ): LocationUsageLog = LocationUsageLog(
        userId = userId,
        channel = channel,
        service = service,
        usedAt = usedAt,
    )

    companion object {
        private val FIRST: Instant = Instant.parse("2026-08-01T00:00:00Z")
        private val SECOND: Instant = Instant.parse("2026-08-10T00:00:00Z")
        private val THIRD: Instant = Instant.parse("2026-08-20T00:00:00Z")
    }
}
