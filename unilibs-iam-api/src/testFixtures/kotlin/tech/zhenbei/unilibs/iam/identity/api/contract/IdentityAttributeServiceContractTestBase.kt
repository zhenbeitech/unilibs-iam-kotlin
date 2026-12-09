package tech.zhenbei.unilibs.iam.identity.contract

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.iam.identity.domain.IdentityAttributeField
import tech.zhenbei.unilibs.iam.identity.service.IdentityAttributeService

/** Provider equivalence for person attribute values; schema is supplied by the provider. */
abstract class IdentityAttributeServiceContractTestBase {
    @JvmField
    protected val ENTERPRISE = 7L
    @JvmField
    protected val IDENTITY_A = "uuid-identity-a"
    @JvmField
    protected val IDENTITY_B = "uuid-identity-b"
    @JvmField
    protected val UNKNOWN_IDENTITY = "uuid-unknown-identity"

    private lateinit var attributes: IdentityAttributeService

    @BeforeEach
    fun setUpService() {
        attributes = newService()
    }

    protected abstract fun newService(): IdentityAttributeService
    protected abstract fun seedField(
        enterpriseId: Long,
        name: String,
        valueType: String,
        optionLabels: List<String>
    ): IdentityAttributeField

    protected abstract fun seedLabelField(
        enterpriseId: Long,
        name: String,
        optionLabels: List<String>
    ): IdentityAttributeField

    protected fun service(): IdentityAttributeService = attributes

    @Test
    fun replaceThenReadRoundTripsAcrossValueTypes() {
        val birthday = seedField(ENTERPRISE, "生日", "date", emptyList())
        val level = seedField(ENTERPRISE, "等级", "select", listOf("VIP", "普通"))
        val channels = seedField(ENTERPRISE, "触达渠道", "multiselect", listOf("电话", "邮件"))
        val values = linkedMapOf<String, Any?>(
            birthday.uuid()!! to "1990-05-01",
            level.uuid()!! to level.options()[0].uuid(),
            channels.uuid()!! to listOf(channels.options()[1].uuid())
        )
        service().replaceValues(ENTERPRISE, IDENTITY_A, values)
        val stored = service().values(ENTERPRISE, IDENTITY_A)
        values.forEach { (key, value) -> assertThat(stored).containsEntry(key, value) }
    }

    @Test
    fun replaceIsPartialAndClearsExplicitly() {
        val birthday = seedField(ENTERPRISE, "生日", "date", emptyList())
        val city = seedField(ENTERPRISE, "城市", "text", emptyList())
        service().replaceValues(
            ENTERPRISE,
            IDENTITY_A,
            mapOf(birthday.uuid()!! to "1990-05-01", city.uuid()!! to "上海")
        )
        service().replaceValues(ENTERPRISE, IDENTITY_A, mapOf(birthday.uuid()!! to "2000-01-01"))
        assertThat(service().values(ENTERPRISE, IDENTITY_A)).containsEntry(birthday.uuid(), "2000-01-01")
            .containsEntry(city.uuid(), "上海")
        service().replaceValues(ENTERPRISE, IDENTITY_A, mapOf(city.uuid()!! to null))
        assertThat(service().values(ENTERPRISE, IDENTITY_A)).doesNotContainKey(city.uuid())
    }

    @Test
    fun unknownFieldOrOptionOrTypeMismatchRejectedAtomically() {
        val level = seedField(ENTERPRISE, "等级", "select", listOf("VIP"))
        val amount = seedField(ENTERPRISE, "消费额", "number", emptyList())
        listOf(
            mapOf("field-no-such" to "x"),
            mapOf(level.uuid()!! to "option-no-such"),
            mapOf(amount.uuid()!! to "not-a-number")
        )
            .forEach { values ->
                assertThatThrownBy { service().replaceValues(ENTERPRISE, IDENTITY_A, values) }.isInstanceOf(
                    RuntimeException::class.java
                )
            }
        assertThat(service().values(ENTERPRISE, IDENTITY_A)).isEmpty()
    }

    @Test
    fun readsAreEmptyForUnknownIdentityWritesRejected() {
        assertThat(service().values(ENTERPRISE, UNKNOWN_IDENTITY)).isEmpty()
        val city = seedField(ENTERPRISE, "城市", "text", emptyList())
        assertThatThrownBy { service().replaceValues(ENTERPRISE, UNKNOWN_IDENTITY, mapOf(city.uuid()!! to "上海")) }
            .isInstanceOf(RuntimeException::class.java).hasMessageContaining("identity")
    }

    @Test
    fun labelFieldsAreExcludedFromAttributeFace() {
        seedField(ENTERPRISE, "城市", "text", emptyList())
        val gender = seedLabelField(ENTERPRISE, "性别标签组", listOf("女", "男"))
        assertThat(service().listFields(ENTERPRISE).map { it.uuid() }).doesNotContain(gender.uuid())
    }

    @Test
    fun batchValuesMatchPerIdentityReads() {
        val city = seedField(ENTERPRISE, "城市", "text", emptyList())
        service().replaceValues(ENTERPRISE, IDENTITY_A, mapOf(city.uuid()!! to "上海"))
        service().replaceValues(ENTERPRISE, IDENTITY_B, mapOf(city.uuid()!! to "北京"))
        val batch = service().valuesByIdentities(ENTERPRISE, listOf(IDENTITY_A, IDENTITY_B, UNKNOWN_IDENTITY))
        assertThat(batch).containsEntry(IDENTITY_A, service().values(ENTERPRISE, IDENTITY_A))
            .containsEntry(IDENTITY_B, service().values(ENTERPRISE, IDENTITY_B))
    }

    @Test
    fun enterprisesAreIsolated() {
        val city = seedField(ENTERPRISE, "城市", "text", emptyList())
        service().replaceValues(ENTERPRISE, IDENTITY_A, mapOf(city.uuid()!! to "上海"))
        assertThat(service().values(999L, IDENTITY_A)).isEmpty()
        assertThat(service().listFields(999L).map { it.uuid() }).doesNotContain(city.uuid())
    }
}
