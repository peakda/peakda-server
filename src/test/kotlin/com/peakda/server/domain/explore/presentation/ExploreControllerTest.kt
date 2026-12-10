package com.peakda.server.domain.explore.presentation

import com.peakda.server.common.exception.GlobalExceptionHandler
import com.peakda.server.domain.cardnews.application.CardNewsQueryService
import com.peakda.server.domain.explore.application.ExploreService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.Mockito.mock
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.accept.ContentNegotiationManager
import org.springframework.web.accept.FixedContentNegotiationStrategy

class ExploreControllerTest {
    private val exploreService = mock(ExploreService::class.java)
    private lateinit var mvc: MockMvc

    @BeforeEach
    fun setUp() {
        mvc = MockMvcBuilders.standaloneSetup(ExploreController(exploreService, mock(CardNewsQueryService::class.java)))
            .setContentNegotiationManager(ContentNegotiationManager(FixedContentNegotiationStrategy(MediaType.APPLICATION_JSON)))
            .setControllerAdvice(GlobalExceptionHandler())
            .build()
    }

    @ParameterizedTest
    @ValueSource(strings = ["month=0", "month=13", "year=1999", "year=2101"])
    fun `지난 축제의 연도와 달이 범위를 벗어나면 400 이다`(query: String) {
        mvc.perform(get("/api/explore/festivals/past?$query"))
            .andExpect(status().isBadRequest)

        verifyNoInteractions(exploreService)
    }
}
