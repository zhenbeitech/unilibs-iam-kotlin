package tech.zhenbei.unilibs.iam.local.identity

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.mockito.Mockito.*
import tech.zhenbei.unilibs.iam.identity.domain.*
import tech.zhenbei.unilibs.iam.identity.persistence.IamIdentityRegistryRepository
import tech.zhenbei.unilibs.iam.identity.persistence.IamIdentityRegistryRepository.IamIdentityRecord
import tech.zhenbei.unilibs.iam.identity.persistence.IamIdentityRegistryRepository.IdentifierRecord
import tech.zhenbei.unilibs.iam.local.identity.service.impl.AbstractIdentityRegistryService
import tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork
import java.util.*
import java.util.function.Supplier
import java.util.function.UnaryOperator

class OpenIdentifierContractTest {
    private val repository = mock(IamIdentityRegistryRepository::class.java)
    private val scope = EnterpriseIdentityScope(7L, IdentitySpace.fromCode("portal"))
    private val row = IamIdentityRecord(11L, "subject-11", "portal", "Name", null, true)

    private fun service(
        policies: IdentityIdentifierPolicies = IdentityIdentifierPolicies.open(),
        work: IamUnitOfWork = IamUnitOfWork.DIRECT
    ) =
        object : AbstractIdentityRegistryService(repository, work, policies) {}

    @Test
    fun `resolve refuses a hit from another space`() {
        val id = IdentityIdentifier(IdentityIdentifierType.fromCode("badge"), "x", null)
        `when`(repository.findByIdentifier(7L, "badge", null, "x")).thenReturn(Optional.of(row))
        assertThat(service().resolve(EnterpriseIdentityScope(7L, IdentitySpace("other")), id)).isEmpty()
    }

    @Test
    fun `self merge verifies existence and tenant scope`() {
        assertThatThrownBy { service().merge(scope, "missing", "missing") }
            .isInstanceOf(NoSuchElementException::class.java)
    }

    @Test
    fun `exact unlink preserves other values and scopes`() {
        `when`(repository.lockIdentity(7L, "subject-11")).thenReturn(Optional.of(row))
        val identifier = IdentityIdentifier(IdentityIdentifierType("badge"), "one", "branch-a")
        service().unlinkIdentifier(scope, IdentityRef("subject-11"), identifier)
        verify(repository).deleteIdentifier(7L, 11L, "badge", "branch-a", "one")
        verify(repository, never()).deleteIdentifiersOfType(any(), any(), any())
    }

    @Test
    fun `null profile patch removes a key and preserves omitted keys under write lock`() {
        val existing = row.copy(profile = mapOf("keep" to "yes", "remove" to "old"))
        `when`(repository.lockIdentity(7L, "subject-11")).thenReturn(Optional.of(existing))
        @Suppress("UNCHECKED_CAST")
        val patch = mapOf("remove" to null, "new" to "value") as Map<String, String>
        service().patchProfile(scope, IdentityRef("subject-11"), patch)
        verify(repository).updateProfile(11L, null, mapOf("keep" to "yes", "new" to "value"))
    }

    @Test
    fun `unknown scoped identifier survives write lookup and storage round trip`() {
        val identifier = IdentityIdentifier(IdentityIdentifierType.fromCode("passport"), "Aa-123", "issuer-x")
        `when`(repository.insertIdentity(7L, "portal", "Name", null, null)).thenReturn(row)
        val service = service()
        val registration = service.register(scope, IdentityDraft("Name", listOf(identifier)))
        verify(repository).insertIdentifier(11L, 7L, "passport", "issuer-x", "Aa-123")
        `when`(repository.findByIdentifier(7L, "passport", "issuer-x", "Aa-123")).thenReturn(Optional.of(row))
        assertThat(service.resolve(scope, identifier)).contains(registration.identity())
        `when`(repository.findIdentityByUuid(7L, "subject-11")).thenReturn(Optional.of(row))
        `when`(repository.listIdentifiers(7L, 11L)).thenReturn(
            listOf(
                IdentifierRecord(
                    "passport",
                    "issuer-x",
                    "Aa-123"
                )
            )
        )
        assertThat(service.identifiersOf(scope, registration.identity())).containsExactly(identifier)
    }

    @Test
    fun `registered normalization applies equally to lookup and linking`() {
        val policy = IdentityIdentifierType(
            "employee_number", "Employee number", IdentityIdentifierType.Scope.REQUIRED,
            UnaryOperator { it.trim().uppercase() }, -10
        )
        val service = service(IdentityIdentifierPolicies(listOf(policy)))
        val raw = IdentityIdentifier(IdentityIdentifierType.fromCode("employee_number"), " aa-1 ", "branch")
        `when`(repository.lockIdentity(7L, "subject-11")).thenReturn(Optional.of(row))
        service.linkIdentifier(scope, IdentityRef("subject-11"), raw)
        service.resolve(scope, raw)
        verify(repository).insertIdentifier(11L, 7L, "employee_number", "branch", "AA-1")
        verify(repository, times(2)).findByIdentifier(7L, "employee_number", "branch", "AA-1")
    }

    @Test
    fun `host scope policy is enforced even when caller sends an unconfigured type`() {
        val policy = IdentityIdentifierType(
            "employee_number", "Employee number", IdentityIdentifierType.Scope.REQUIRED,
            UnaryOperator.identity(), 0
        )
        val service = service(IdentityIdentifierPolicies(listOf(policy)))
        val unscoped = IdentityIdentifier(IdentityIdentifierType.fromCode("employee_number"), "a", null)
        assertThatThrownBy { service.resolve(scope, unscoped) }.isInstanceOf(IllegalArgumentException::class.java)
        verifyNoInteractions(repository)
    }

    @Test
    fun `matching priority comes from registration and does not privilege a built in code`() {
        val policy = IdentityIdentifierType(
            "passport", "Passport", IdentityIdentifierType.Scope.OPTIONAL,
            UnaryOperator.identity(), -1
        )
        `when`(repository.findByIdentifier(7L, "passport", null, "P1")).thenReturn(Optional.of(row))
        `when`(repository.lockIdentity(7L, "subject-11")).thenReturn(Optional.of(row))
        val service = service(IdentityIdentifierPolicies(listOf(policy)))
        val passport = IdentityIdentifier(IdentityIdentifierType.fromCode("passport"), "P1", null)
        val phone = IdentityIdentifier(IdentityIdentifierType.PHONE, "12345678901", null)
        service.register(scope, IdentityDraft(null, listOf(phone, passport)))
        verify(repository, never()).findByIdentifier(7L, "phone", null, "12345678901")
    }

    @Test
    fun `no implicit country or product identifier normalization exists`() {
        val phone = IdentityIdentifier(IdentityIdentifierType.PHONE, "13800138000", null)
        assertThat(phone.value()).isEqualTo("13800138000")
        assertThat(IdentityIdentifierType.fromCode("passport")).isEqualTo(IdentityIdentifierType("passport"))
        assertThatThrownBy {
            IdentityIdentifierPolicies(
                listOf(
                    IdentityIdentifierType.PHONE,
                    IdentityIdentifierType("phone")
                )
            )
        }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `all register writes execute inside the supplied command boundary`() {
        var active = false
        val work = object : IamUnitOfWork {
            override fun <T : Any?> execute(command: Supplier<T>): T {
                assertThat(active).isFalse()
                active = true
                return try {
                    command.get()
                } finally {
                    active = false
                }
            }
        }
        `when`(repository.insertIdentity(7L, "portal", "Name", null, null)).thenAnswer {
            assertThat(active).isTrue()
            row
        }
        `when`(repository.insertIdentifier(11L, 7L, "passport", null, "P1")).thenAnswer {
            assertThat(active).isTrue()
            throw IllegalStateException("injected write failure")
        }
        assertThatThrownBy {
            service(work = work).register(
                scope, IdentityDraft(
                    "Name", listOf(
                        IdentityIdentifier(IdentityIdentifierType.fromCode("passport"), "P1", null)
                    )
                )
            )
        }.hasMessage("injected write failure")
        assertThat(active).isFalse()
    }
}
