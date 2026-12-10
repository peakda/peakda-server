package com.peakda.server.domain.cardnews.presentation

import com.peakda.server.common.exception.GlobalExceptionHandler
import com.peakda.server.common.security.cookie.CookieProperties
import com.peakda.server.domain.cardnews.application.PartnerLinkClickService
import com.peakda.server.domain.cardnews.exception.PartnerLinkNotFoundException
import jakarta.servlet.http.Cookie
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.anyLong
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.accept.ContentNegotiationManager
import org.springframework.web.accept.FixedContentNegotiationStrategy
import java.net.URI
import java.time.Instant
import java.time.LocalDate

class PartnerLinkControllerTest {
    private val clickService = mock(PartnerLinkClickService::class.java)
    private lateinit var mvc: MockMvc

    @BeforeEach
    fun setUp() {
        mvc = MockMvcBuilders.standaloneSetup(
            PartnerLinkController(clickService, CookieProperties(domain = null, secure = true, sameSite = "Lax")),
        )
            .setContentNegotiationManager(ContentNegotiationManager(FixedContentNegotiationStrategy(MediaType.APPLICATION_JSON)))
            .setControllerAdvice(GlobalExceptionHandler())
            .build()
    }

    @Test
    fun `기기 쿠키가 있으면 그 값으로 기록하고 쿠키를 새로 쓰지 않고 제휴 URL로 이동한다`() {
        `when`(clickService.click(anyLong(), anyString(), anyInstant(), anyDate())).thenReturn(URI("https://partner.example.com/stay?id=1"))

        mvc.perform(get("/api/card-news/partner-links/7/go").cookie(Cookie("device-id", "device-abc")))
            .andExpect(status().isFound)
            .andExpect(header().string(HttpHeaders.LOCATION, "https://partner.example.com/stay?id=1"))
            .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))

        val deviceId = ArgumentCaptor.forClass(String::class.java)
        verify(clickService).click(org.mockito.ArgumentMatchers.eq(7L), deviceId.capture() ?: "", anyInstant(), anyDate())
        org.assertj.core.api.Assertions.assertThat(deviceId.value).isEqualTo("device-abc")
    }

    @Test
    fun `기기 쿠키가 없으면 새 기기 ID 를 발급한다`() {
        `when`(clickService.click(anyLong(), anyString(), anyInstant(), anyDate())).thenReturn(URI("https://partner.example.com/"))

        mvc.perform(get("/api/card-news/partner-links/7/go"))
            .andExpect(status().isFound)
            .andExpect(header().string(HttpHeaders.SET_COOKIE, org.hamcrest.Matchers.startsWith("device-id=")))
    }

    @Test
    fun `링크가 없거나 꺼져 있으면 404 이고 쿠키를 쓰지 않는다`() {
        `when`(clickService.click(anyLong(), anyString(), anyInstant(), anyDate())).thenThrow(PartnerLinkNotFoundException())

        mvc.perform(get("/api/card-news/partner-links/7/go"))
            .andExpect(status().isNotFound)
            .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
    }

    private fun anyString(): String = org.mockito.ArgumentMatchers.anyString() ?: ""

    private fun anyInstant(): Instant = org.mockito.ArgumentMatchers.any(Instant::class.java) ?: Instant.EPOCH

    private fun anyDate(): LocalDate = org.mockito.ArgumentMatchers.any(LocalDate::class.java) ?: LocalDate.EPOCH
}
