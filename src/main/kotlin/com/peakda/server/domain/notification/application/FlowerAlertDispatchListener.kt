package com.peakda.server.domain.notification.application

import com.peakda.server.domain.spot.application.SpotRecordPublishedEvent
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionPhase
import org.springframework.transaction.event.TransactionalEventListener

@Component
class FlowerAlertDispatchListener(
    private val dispatchService: FlowerAlertDispatchService,
) {
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onSpotRecordPublished(event: SpotRecordPublishedEvent) {
        dispatchService.dispatch(event)
    }
}
