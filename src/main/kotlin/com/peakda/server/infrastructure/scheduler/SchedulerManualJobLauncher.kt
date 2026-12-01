package com.peakda.server.infrastructure.scheduler

import com.peakda.server.domain.admin.application.ManualJobLauncher
import org.springframework.stereotype.Component

/** 스케줄러 등록 잡을 [ManualJobExecutor] 의 비동기 실행으로 넘기는 [ManualJobLauncher] 구현. */
@Component
class SchedulerManualJobLauncher(
    private val registry: ManualJobRegistry,
    private val executor: ManualJobExecutor,
) : ManualJobLauncher {

    override fun jobNames(): List<String> = registry.names()

    override fun launch(jobName: String) {
        val job = requireNotNull(registry.find(jobName)) { "등록되지 않은 수동 실행 잡입니다: $jobName" }
        executor.execute(job)
    }
}
