package tech.zhenbei.unilibs.iam.identity.domain

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import tools.jackson.databind.ObjectMapper

class OpenIdentifierSerializationTest {
    private val json = ObjectMapper()

    @Test
    fun customScopedIdentifierKeepsItsCodeAndValueAcrossJson() {
        val identifier = IdentityIdentifier(IdentityIdentifierType.fromCode("passport"), "Aa-123", "issuer-x")
        val serialized = json.writeValueAsString(identifier)
        assertThat(json.readTree(serialized).get("type").asText()).isEqualTo("passport")
        assertThat(json.readValue(serialized, IdentityIdentifier::class.java)).isEqualTo(identifier)
    }

    @Test
    fun arbitrarySpaceIsAScalarCode() {
        val space = IdentitySpace.fromCode("contractors")
        assertThat(json.writeValueAsString(space)).isEqualTo("\"contractors\"")
        assertThat(json.readValue("\"contractors\"", IdentitySpace::class.java)).isEqualTo(space)
    }
}
