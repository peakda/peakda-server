package com.peakda.server.domain.notification.presentation

import com.peakda.server.common.response.ApiResponse
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.domain.collection.entity.CollectionFlower
import com.peakda.server.domain.notification.application.FlowerAlertSubscriptionService
import com.peakda.server.domain.notification.presentation.response.FlowerAlertSubscriptionsResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/users/me/flower-alerts")
class FlowerAlertSubscriptionController(
    private val flowerAlertSubscriptionService: FlowerAlertSubscriptionService,
) : FlowerAlertSubscriptionControllerDocs {

    override fun list(principal: PrincipalDetails): ResponseEntity<ApiResponse<FlowerAlertSubscriptionsResponse>> {
        val flowers = flowerAlertSubscriptionService.subscribedFlowers(requireNotNull(principal.getUser().id))
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK, FlowerAlertSubscriptionsResponse(flowers)))
    }

    override fun subscribe(principal: PrincipalDetails, flower: CollectionFlower): ResponseEntity<ApiResponse<Unit>> {
        flowerAlertSubscriptionService.subscribe(requireNotNull(principal.getUser().id), flower)
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK))
    }

    override fun unsubscribe(principal: PrincipalDetails, flower: CollectionFlower): ResponseEntity<ApiResponse<Unit>> {
        flowerAlertSubscriptionService.unsubscribe(requireNotNull(principal.getUser().id), flower)
        return ResponseEntity.ok(ApiResponse.success(HttpStatus.OK))
    }
}
