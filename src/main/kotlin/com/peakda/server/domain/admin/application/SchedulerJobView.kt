package com.peakda.server.domain.admin.application

/** 잡 목록의 한 행. 실행 이력이 없는 잡은 [latestRun] 이 null 이다. */
data class SchedulerJobView(
    val jobName: String,
    val latestRun: SchedulerJobRunView?,
)
