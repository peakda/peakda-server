package com.peakda.server.infrastructure.scheduler.winter

import com.peakda.server.domain.winter.application.WinterNotificationDispatchService
import com.peakda.server.infrastructure.scheduler.JobLogger
import com.peakda.server.infrastructure.scheduler.ManualTriggerableJob
import com.peakda.server.infrastructure.scheduler.SchedulerProperties
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class WinterNotificationDispatchJob(
    private val service: WinterNotificationDispatchService,
    private val props: SchedulerProperties,
    private val jobLogger: JobLogger,
) : ManualTriggerableJob {
    override val jobName: String
        get() = JOB_NAME

    /** 할 일이 없으면 실행 이력을 남기지 않는다. */
    @Scheduled(fixedDelayString = "\${external.scheduler.winter.notification-dispatch.fixed-delay}")
    fun run() {
        val enabled = props.enabled && props.winter.notificationDispatch.enabled
        if (enabled && !service.hasPending()) return
        jobLogger.runIfEnabled(JOB_NAME, enabled) { execute() }
    }

    override fun runNow() {
        jobLogger.runManually(JOB_NAME) { execute() }
    }

    private fun execute(): Map<String, Any?> =
        mapOf(JobLogger.KEY_PROCESSED to service.dispatchPending())

    companion object {
        const val JOB_NAME = "winterNotificationDispatch"
    }
}
