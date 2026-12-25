package com.peakda.server.domain.cardnews.presentation

import com.peakda.server.common.security.cookie.CookieProperties
import com.peakda.server.common.security.cookie.CookieUtils
import com.peakda.server.domain.cardnews.application.PartnerLinkClickService
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@RestController
@RequestMapping("/api/card-news/partner-links")
class PartnerLinkController(
    private val partnerLinkClickService: PartnerLinkClickService,
    private val cookieProperties: CookieProperties,
) : PartnerLinkControllerDocs {

    override fun go(linkId: Long, request: HttpServletRequest, response: HttpServletResponse): ResponseEntity<Unit> {
        val cookieDeviceId = CookieUtils.getDeviceIdFromCookies(request.cookies, cookieProperties)
            ?.takeIf(DEVICE_ID_PATTERN::matches)
        val deviceId = cookieDeviceId ?: UUID.randomUUID().toString()
        val location = partnerLinkClickService.click(linkId, deviceId, Instant.now(), LocalDate.now(KST))
        if (cookieDeviceId == null) {
            response.addHeader(HttpHeaders.SET_COOKIE, CookieUtils.createDeviceIdCookie(deviceId, cookieProperties).toString())
        }
        return ResponseEntity.status(HttpStatus.FOUND).location(location).build()
    }

    companion object {
        private val KST = ZoneId.of("Asia/Seoul")
        private val DEVICE_ID_PATTERN = Regex("^[!-~]{1,100}$")
    }
}
