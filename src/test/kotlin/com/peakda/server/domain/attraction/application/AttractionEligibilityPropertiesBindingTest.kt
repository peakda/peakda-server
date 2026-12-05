package com.peakda.server.domain.attraction.application

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.context.properties.bind.Binder
import org.springframework.boot.context.properties.source.ConfigurationPropertySources
import org.springframework.boot.env.YamlPropertySourceLoader
import org.springframework.core.env.StandardEnvironment
import org.springframework.core.io.ClassPathResource

class AttractionEligibilityPropertiesBindingTest {

    private val properties: AttractionEligibilityProperties = run {
        val environment = StandardEnvironment()
        YamlPropertySourceLoader().load("application", ClassPathResource("application.yml"))
            .forEach { environment.propertySources.addLast(it) }
        Binder(ConfigurationPropertySources.get(environment))
            .bind("peakda.attraction", AttractionEligibilityProperties::class.java)
            .get()
    }

    @Test
    fun `웰니스 업체형 분류만 제외하고 치유의숲·해양치유는 남긴다`() {
        assertThat(properties.excludedCategoryCodes).containsExactlyInAnyOrder(
            "EX050100", "EX050200", "EX050300", "EX050400", "EX050500", "EX050800",
        )
        assertThat(properties.isEligible("12", "EX050100")).isFalse()
        assertThat(properties.isEligible("12", "EX050600")).isTrue()
        assertThat(properties.isEligible("12", "EX050700")).isTrue()
        assertThat(properties.isEligible("12", null)).isTrue()
    }
}
