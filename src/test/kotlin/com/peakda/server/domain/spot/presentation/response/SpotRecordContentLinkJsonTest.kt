package com.peakda.server.domain.spot.presentation.response

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.peakda.server.domain.spot.entity.ContentLinkPlatform
import com.peakda.server.domain.spot.entity.ContentLinkType
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SpotRecordContentLinkJsonTest {

    private val mapper = jacksonObjectMapper()

    @Test
    fun `표시를 넣지 않는 v1 피드의 링크에는 type 필드가 나가지 않는다`() {
        val legacy = mapper.readTree(mapper.writeValueAsString(SpotRecordResponse.ContentLink("https://youtu.be/x", ContentLinkPlatform.YOUTUBE)))
        val current = mapper.readTree(
            mapper.writeValueAsString(SpotRecordResponse.ContentLink("https://youtu.be/x", ContentLinkPlatform.YOUTUBE, ContentLinkType.AD)),
        )

        assertThat(legacy.fieldNames().asSequence().toList()).containsExactly("url", "platform")
        assertThat(current.path("type").asText()).isEqualTo("AD")
    }
}
