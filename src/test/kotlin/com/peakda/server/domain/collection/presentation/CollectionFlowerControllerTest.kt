package com.peakda.server.domain.collection.presentation

import com.peakda.server.common.exception.GlobalExceptionHandler
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.accept.ContentNegotiationManager
import org.springframework.web.accept.FixedContentNegotiationStrategy

class CollectionFlowerControllerTest {
    private lateinit var mvc: MockMvc

    @BeforeEach
    fun setUp() {
        mvc = MockMvcBuilders.standaloneSetup(CollectionFlowerController())
            .setContentNegotiationManager(ContentNegotiationManager(FixedContentNegotiationStrategy(MediaType.APPLICATION_JSON)))
            .setControllerAdvice(GlobalExceptionHandler())
            .build()
    }

    @Test
    fun `도감 꽃 19종을 계절 순 고정 순서로 준다`() {
        mvc.perform(get("/api/collection/flowers"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.length()").value(19))
            .andExpect(jsonPath("$.data[0].flower").value("PLUM"))
            .andExpect(jsonPath("$.data[6].flower").value("TULIP"))
            .andExpect(jsonPath("$.data[9].flower").value("SUNFLOWER"))
            .andExpect(jsonPath("$.data[17].flower").value("CAMELLIA"))
            .andExpect(jsonPath("$.data[18].flower").value("CHRISTMAS_TREE"))
            .andExpect(jsonPath("$.data[18].displayName").value("트리 명소"))
            .andExpect(jsonPath("$.data[18].season").value("WINTER"))
    }

    @Test
    fun `평년 절정 기간은 MM-dd 로 주고 데이터가 없는 꽃은 null 이다`() {
        mvc.perform(get("/api/collection/flowers"))
            .andExpect(jsonPath("$.data[1].flower").value("CHERRY"))
            .andExpect(jsonPath("$.data[1].typicalPeakFrom").value("03-25"))
            .andExpect(jsonPath("$.data[1].typicalPeakTo").value("04-15"))
            .andExpect(jsonPath("$.data[17].typicalPeakFrom").value("12-01"))
            .andExpect(jsonPath("$.data[17].typicalPeakTo").value("03-15"))
            .andExpect(jsonPath("$.data[6].typicalPeakFrom").doesNotExist())
            .andExpect(jsonPath("$.data[6].typicalPeakTo").doesNotExist())
    }
}
