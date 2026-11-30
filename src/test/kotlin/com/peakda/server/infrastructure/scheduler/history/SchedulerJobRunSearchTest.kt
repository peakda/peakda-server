package com.peakda.server.infrastructure.scheduler.history

import com.peakda.server.common.test.IntegrationTestSupport
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * 잡 실행 이력 검색이 잡 이름·상태·시작 시각 하한의 모든 조합에서 조건별 AND 결과와 같은지,
 * 시작 시각 하한을 포함하고 시작 시각이 아닌 id 내림차순을 유지하는지 실제 PostgreSQL 로 확인한다.
 */
class SchedulerJobRunSearchTest : IntegrationTestSupport() {

    @Autowired
    lateinit var repository: SchedulerJobRunRepository

    @Test
    @Transactional
    fun `잡 이름 상태 시작 시각 하한의 모든 조합이 조건별 AND 결과와 같다`() {
        val since = Instant.parse("2026-09-01T00:00:00Z")
        repository.saveAllAndFlush(
            listOf(
                SchedulerJobRun("q2Job", since.plusSeconds(60), status = SchedulerJobStatus.FAILED),
                SchedulerJobRun("q2Job", since, status = SchedulerJobStatus.FAILED),
                SchedulerJobRun("q2Job", since.minusSeconds(1), status = SchedulerJobStatus.FAILED),
                SchedulerJobRun("q2Job", since.plusSeconds(30), status = SchedulerJobStatus.COMPLETED),
                SchedulerJobRun("q2Other", since.plusSeconds(90), status = SchedulerJobStatus.FAILED),
                SchedulerJobRun("q2Job", since.minusSeconds(60), status = SchedulerJobStatus.COMPLETED),
            ),
        )
        val all = repository.findAll()

        for (jobName in listOf(null, "q2Job")) {
            for (status in listOf(null, SchedulerJobStatus.FAILED)) {
                for (from in listOf(null, since)) {
                    val expected = all
                        .filter { jobName == null || it.jobName == jobName }
                        .filter { status == null || it.status == status }
                        .filter { from == null || !it.startedAt.isBefore(from) }
                        .mapNotNull { it.id }
                        .sortedDescending()
                    val combination = "job=$jobName, status=$status, since=$from"

                    val unpaged = repository.findRuns(jobName, status, from, Pageable.unpaged())
                    val firstPage = repository.findRuns(jobName, status, from, PageRequest.of(0, 2))
                    val beyond = repository.findRuns(jobName, status, from, PageRequest.of(expected.size, 1))

                    assertThat(unpaged.content.map { it.id }).describedAs(combination).isEqualTo(expected)
                    assertThat(firstPage.content.map { it.id }).describedAs(combination).isEqualTo(expected.take(2))
                    assertThat(beyond.content).describedAs(combination).isEmpty()
                    assertThat(listOf(firstPage, beyond).map { it.totalElements }).describedAs(combination)
                        .containsOnly(expected.size.toLong())
                }
            }
        }
    }
}
