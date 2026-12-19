package com.peakda.server.domain.feed.presentation.v2

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.peakda.server.common.test.IntegrationTestSupport
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.context.WebApplicationContext

class FeedOpenApiSchemaTest : IntegrationTestSupport() {

    @Autowired
    lateinit var context: WebApplicationContext

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @Test
    fun `피드와 도감의 중첩 타입은 기록·관심 꽃 타입과 다른 스키마 이름을 쓴다`() {
        val schemas = document().path("components").path("schemas")
        fun refOf(schema: String, field: String): String {
            val property = schemas.path(schema).path("properties").path(field)
            val ref = property.path("items").path("\$ref").asText().ifEmpty { property.path("\$ref").asText() }
            return ref.substringAfterLast('/')
        }
        fun fieldsOf(schema: String) = schemas.path(schema).path("properties").properties().map { it.key }

        assertThat(refOf("FeedRecordSummaryResponse", "user")).isEqualTo("FeedUserSummary")
        assertThat(refOf("FeedRecordSummaryResponse", "plants")).isEqualTo("FeedPlantSummary")
        assertThat(refOf("FeedRecordSummaryResponse", "photos")).isEqualTo("FeedPhotoEntry")
        assertThat(schemas.has("FeedContentLink")).isTrue()
        assertThat(refOf("FeedRecordResponse", "spot")).isEqualTo("FeedSpotSummary")
        assertThat(fieldsOf("FeedUserSummary")).contains("following")
        assertThat(fieldsOf("FeedPlantSummary")).contains("collectionFlower", "flowerKey")
        assertThat(fieldsOf("FeedPhotoEntry")).contains("width", "height")
        assertThat(fieldsOf("UserSummary")).doesNotContain("following")
        assertThat(fieldsOf("PlantSummary")).doesNotContain("flowerKey")

        assertThat(refOf("CollectionSummaryResponse", "items")).isEqualTo("CollectionItem")
        assertThat(fieldsOf("CollectionItem")).contains("flower", "season", "collected")
        assertThat(fieldsOf("Item")).contains("category")
    }

    private fun document(): JsonNode {
        val body = MockMvcBuilders.webAppContextSetup(context).build()
            .perform(get("/v3/api-docs/99-all"))
            .andReturn().response.contentAsString
        return objectMapper.readTree(body)
    }
}
