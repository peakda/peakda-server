package com.peakda.server.infrastructure.scheduler.pubdata

import com.peakda.server.domain.festival.application.FestivalClassificationService
import com.peakda.server.infrastructure.scheduler.JobLogger
import com.peakda.server.infrastructure.scheduler.ManualTriggerableJob
import org.springframework.stereotype.Component

// 기존 축제의 탐색 묶음과 회차 묶음을 한 번 채우는 수동 잡. 이후 동기화와 관리자 저장은 저장할 때 정한다.
@Component
class FestivalClassificationJob(
    private val classificationService: FestivalClassificationService,
    private val jobLogger: JobLogger,
) : ManualTriggerableJob {
    override val jobName: String
        get() = JOB_NAME

    override fun runNow() {
        jobLogger.runManually(JOB_NAME) { mapOf(JobLogger.KEY_PROCESSED to classificationService.reclassifyFestivals()) }
    }

    companion object {
        const val JOB_NAME = "festivalClassification"
    }
}
