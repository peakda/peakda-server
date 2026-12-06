package com.peakda.server.common.openapi

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.peakda.server.common.test.IntegrationTestSupport
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.context.WebApplicationContext
import java.nio.file.Files
import java.nio.file.Path

/**
 * 관리자 화면(peakda-admin)은 13-admin 그룹 문서로 요청 타입을 만든다.
 * 목록 API 는 실제로 `?page=0&size=20` 을 받으므로 문서에도 `page`·`size` 가 펼쳐져 있어야 한다.
 * `pageRequest` 객체 하나로 문서화되면 생성된 클라이언트가 `pageRequest[page]=0` 처럼 보내 서버가 무시한다.
 */
class AdminOpenApiContractTest : IntegrationTestSupport() {

    @Autowired
    lateinit var context: WebApplicationContext

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @Test
    fun `관리자 목록 API 문서는 페이지 요청을 page·size 쿼리로 펼친다`() {
        val document = adminDocument()
        val operations = document.path("paths").properties().flatMap { (path, item) ->
            item.properties().map { (method, operation) -> "${method.uppercase()} $path" to operation }
        }
        val parameterNames = operations.associate { (name, operation) ->
            name to operation.path("parameters").map { it.path("name").asText() }
        }

        assertThat(parameterNames.filterValues { "pageRequest" in it }.keys).isEmpty()
        assertThat(parameterNames.filterValues { "page" in it }.keys)
            .contains("GET /api/admin/reports", "GET /api/admin/users", "GET /api/admin/jobs/runs")
            .allSatisfy { assertThat(parameterNames[it]).contains("size") }
    }

    private fun adminDocument(): JsonNode {
        val mockMvc = MockMvcBuilders.webAppContextSetup(context).build()
        val body = mockMvc.perform(
            org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/v3/api-docs/13-admin"),
        ).andReturn().response.contentAsString
        // 관리자 화면이 dev 반영 전에도 같은 문서로 타입을 만들 수 있도록 빌드 디렉터리에 남긴다.
        Files.createDirectories(Path.of("build/openapi"))
        Files.writeString(Path.of("build/openapi/13-admin.json"), body)
        return objectMapper.readTree(body)
    }
}
