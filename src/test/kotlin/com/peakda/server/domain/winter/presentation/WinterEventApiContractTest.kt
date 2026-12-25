package com.peakda.server.domain.winter.presentation

import com.fasterxml.jackson.databind.ObjectMapper
import com.peakda.server.common.exception.GlobalExceptionHandler
import com.peakda.server.common.security.principal.PrincipalDetails
import com.peakda.server.common.test.IntegrationTestSupport
import com.peakda.server.domain.auth.oauth.model.OAuth2LoginType
import com.peakda.server.domain.user.entity.User
import com.peakda.server.domain.user.repository.UserRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.core.MethodParameter
import org.springframework.http.MediaType
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.support.WebDataBinderFactory
import org.springframework.web.context.request.NativeWebRequest
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.method.support.ModelAndViewContainer

/** 겨울 화면과 약속한 요청·응답 모양을 고정한다. */
@Transactional
class WinterEventApiContractTest : IntegrationTestSupport() {

    @Autowired lateinit var controller: WinterEventController
    @Autowired lateinit var mapper: ObjectMapper
    @Autowired lateinit var users: UserRepository

    private lateinit var mvc: MockMvc
    private lateinit var current: User

    @BeforeEach
    fun setUp() {
        current = user("winter-api-1", "겨울하나")
        mvc = MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(GlobalExceptionHandler())
            .setMessageConverters(MappingJackson2HttpMessageConverter(mapper))
            .setCustomArgumentResolvers(object : HandlerMethodArgumentResolver {
                override fun supportsParameter(parameter: MethodParameter) = parameter.parameterType == PrincipalDetails::class.java
                override fun resolveArgument(
                    parameter: MethodParameter,
                    container: ModelAndViewContainer?,
                    request: NativeWebRequest,
                    factory: WebDataBinderFactory?,
                ): Any = mock(PrincipalDetails::class.java).also { `when`(it.getUser()).thenReturn(current) }
            })
            .build()
    }

    @Test
    fun `결과 저장부터 함께 칸 완료까지 약속한 이름과 값으로 주고받는다`() {
        mvc.get("/api/winter/bingo").andExpect {
            status { isOk() }
            jsonPath("$.code") { value("SUCCESS") }
            jsonPath("$.data") { doesNotHaveJsonPath() }
        }
        mvc.put("/api/winter/test-result") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"winterType":"cfm","testedAt":"2026-12-24T09:00:00+09:00"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.data.winterType") { value("cfm") }
            jsonPath("$.data.testedAt") { value("2026-12-24T00:00:00Z") }
            jsonPath("$.data.togetherCompleted") { value(false) }
        }
        mvc.post("/api/winter/bingo").andExpect {
            status { isOk() }
            jsonPath("$.data.completed[0].missionKey") { value("wintertest") }
            jsonPath("$.data.waiting") { isEmpty() }
            jsonPath("$.data.seenLineCount") { value(0) }
        }
        val issued = mvc.post("/api/winter/invites") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"missionKey":"together_test"}"""
        }.andExpect { jsonPath("$.data.missionKey") { value("together_test") } }.andReturn()
        val code = mapper.readTree(issued.response.contentAsString).at("/data/code").asText()

        current = user("winter-api-2", "겨울둘")
        mvc.get("/api/winter/invites/$code").andExpect {
            jsonPath("$.data.inviter.nickname") { value("겨울하나") }
            jsonPath("$.data.inviter.winterType") { value("cfm") }
        }
        mvc.put("/api/winter/test-result") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"winterType":"opr","testedAt":"2026-12-24T00:00:00Z","inviteCode":"$code"}"""
        }.andExpect {
            jsonPath("$.data.togetherCompleted") { value(true) }
            jsonPath("$.data.bingo.togetherNotice.missionKey") { value("together_test") }
            jsonPath("$.data.bingo.togetherNotice.role") { value("invitee") }
            jsonPath("$.data.bingo.completed[?(@.missionKey=='together_test')].partner.nickname") { value("겨울하나") }
        }
        mvc.post("/api/winter/bingo/notices/seen") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"seenLineCount":1,"togetherMissionKey":"together_test"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.data.togetherNotice") { doesNotExist() }
        }
    }

    @Test
    fun `모르는 유형이나 빠진 값은 잘못된 요청이다`() {
        listOf("""{"winterType":"xyz"}""", "{}").forEach { body ->
            mvc.put("/api/winter/test-result") {
                contentType = MediaType.APPLICATION_JSON
                content = body
            }.andExpect {
                status { isBadRequest() }
                jsonPath("$.code") { value("INVALID_REQUEST") }
            }
        }
        mvc.get("/api/winter/invites/unknown").andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("WINTER_INVITE_NOT_FOUND") }
        }
    }

    private fun user(providerId: String, nickname: String): User =
        users.saveAndFlush(User(OAuth2LoginType.KAKAO, providerId, nickname))
}
