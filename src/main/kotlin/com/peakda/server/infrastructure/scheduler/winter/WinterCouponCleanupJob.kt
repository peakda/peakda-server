package com.peakda.server.infrastructure.scheduler.winter

import com.peakda.server.domain.winter.application.WinterCouponCleanupService
import com.peakda.server.infrastructure.scheduler.JobLogger
import com.peakda.server.infrastructure.scheduler.ManualTriggerableJob
import com.peakda.server.infrastructure.scheduler.SchedulerProperties
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class WinterCouponCleanupJob(
    private val service: WinterCouponCleanupService,
    private val props: SchedulerProperties,
    private val jobLogger: JobLogger,
) : ManualTriggerableJob {
    override val jobName: String
        get() = JOB_NAME

    /** 할 일이 없으면 실행 이력을 남기지 않는다. */
    @Scheduled(cron = "\${external.scheduler.winter.coupon-cleanup.cron}", zone = "Asia/Seoul")
    fun run() {
        val enabled = props.enabled && props.winter.couponCleanup.enabled
        if (enabled && !service.hasWork()) return
        jobLogger.runIfEnabled(JOB_NAME, enabled) { execute() }
    }

    override fun runNow() {
        jobLogger.runManually(JOB_NAME) { execute() }
    }

    private fun execute(): Map<String, Any?> =
        mapOf(JobLogger.KEY_PROCESSED to service.cleanUp())

    companion object {
        const val JOB_NAME = "winterCouponCleanup"
    }
}
