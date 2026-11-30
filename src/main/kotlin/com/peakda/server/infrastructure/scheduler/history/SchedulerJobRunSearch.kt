package com.peakda.server.infrastructure.scheduler.history

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.Instant

interface SchedulerJobRunSearch {
    /**
     * 잡 이름·상태·시작 시각 하한([since] 포함)을 선택 조건으로 실행 이력을 조회한다. 값이 있는 조건만 AND 로 결합한다.
     *
     * 정렬은 항상 id 내림차순이다. 고유한 id 가 첫 정렬 키라 [pageable] 의 Sort 는 결과에 영향이 없어 적용하지 않는다.
     */
    fun findRuns(
        jobName: String?,
        status: SchedulerJobStatus?,
        since: Instant?,
        pageable: Pageable,
    ): Page<SchedulerJobRun>
}
