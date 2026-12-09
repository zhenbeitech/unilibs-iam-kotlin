package tech.zhenbei.unilibs.iam.identity.domain

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import tools.jackson.databind.ObjectMapper
import tools.jackson.databind.PropertyNamingStrategies
import tools.jackson.databind.json.JsonMapper
import java.util.function.UnaryOperator

class ServiceModelCompatibilityTest {
    private val json = ObjectMapper()

    @Test
    fun `identifier policies normalize once and keep scoped types and JSON shape`() {
        val type = IdentityIdentifierType(
            "passport", "Passport", IdentityIdentifierType.Scope.REQUIRED,
            UnaryOperator { it.trim().uppercase() }, 10
        )
        val identifier = IdentityIdentifier(type, " aa-123 ", "issuer-x")
        assertThat(identifier.value()).isEqualTo("AA-123")
        assertThat(json.readTree(json.writeValueAsString(identifier)).propertyNames().toSet())
            .containsExactlyInAnyOrder("type", "value", "scopeRef")
        assertThat(json.readValue(json.writeValueAsString(identifier), IdentityIdentifier::class.java))
            .isEqualTo(identifier)
        assertThatThrownBy { IdentityIdentifier(type, "x", null) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `draft snapshots collections and preserves null defaults and constructor overload`() {
        val identifiers = mutableListOf(IdentityIdentifier(IdentityIdentifierType.EMAIL, "a@example.test", null))
        val profile = mutableMapOf("title" to "Engineer")
        val draft = IdentityDraft("A", identifiers, profile)
        identifiers.clear()
        profile.clear()
        assertThat(draft.identifiers()).hasSize(1)
        assertThat(draft.profile()).containsEntry("title", "Engineer")
        assertThatThrownBy { (draft.identifiers() as MutableList).clear() }
            .isInstanceOf(UnsupportedOperationException::class.java)
        assertThat(IdentityDraft(null, null).identifiers()).isEmpty()
        assertThat(IdentityDraft(null, null, null).profile()).isEmpty()
        assertThat(json.readValue(json.writeValueAsString(draft), IdentityDraft::class.java)).isEqualTo(draft)
    }

    @Test
    fun `batch misses remain ordered and null references survive JSON`() {
        val identifier = IdentityIdentifier(IdentityIdentifierType.EMAIL, "missing@example.test", null)
        val result = IdentityResolveResults(listOf(IdentityResolveResults.Item(identifier, null)))
        val restored = json.readValue(json.writeValueAsString(result), IdentityResolveResults::class.java)
        assertThat(restored).isEqualTo(result)
        assertThat(restored.items().single().identity()).isNull()
    }

    @Test
    fun `host snake case naming still applies to constructor properties`() {
        val snakeCase = JsonMapper.builder().propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE).build()
        val draft =
            IdentityDraft("A", listOf(IdentityIdentifier(IdentityIdentifierType.EMAIL, "a@example.test", "scope")))
        val serialized = snakeCase.writeValueAsString(draft)
        val tree = snakeCase.readTree(serialized)
        assertThat(tree.has("display_name")).isTrue()
        assertThat(tree.has("displayName")).isFalse()
        assertThat(tree.get("identifiers").get(0).has("scope_ref")).isTrue()
        assertThat(snakeCase.readValue(serialized, IdentityDraft::class.java)).isEqualTo(draft)
    }
}
