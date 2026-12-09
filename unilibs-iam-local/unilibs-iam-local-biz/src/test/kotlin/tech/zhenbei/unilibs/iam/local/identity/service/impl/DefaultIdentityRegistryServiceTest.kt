package tech.zhenbei.unilibs.iam.local.identity.service.impl

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import tech.zhenbei.unilibs.iam.identity.domain.*
import tech.zhenbei.unilibs.iam.identity.persistence.IamIdentityRegistryRepository
import tech.zhenbei.unilibs.iam.identity.persistence.IamIdentityRegistryRepository.IamIdentityRecord
import java.util.*
import java.util.List

@ExtendWith(MockitoExtension::class)
class DefaultIdentityRegistryServiceTest {

    companion object {
        private val SCOPE = EnterpriseIdentityScope(1L, IdentitySpace.fromCode("portal"))
        private val PHONE =
            IdentityIdentifier(IdentityIdentifierType.PHONE, "+8613800138000", null)
        private val UNIONID =
            IdentityIdentifier(IdentityIdentifierType.fromCode("external_subject"), "union-1", null)
    }

    @Mock
    private lateinit var repository: IamIdentityRegistryRepository
    private val service
        get() = DefaultIdentityRegistryService(
            repository,
            tech.zhenbei.unilibs.iam.transaction.IamUnitOfWork.DIRECT
        )

    @Test
    fun register_creates_new_identity_and_links_all_identifiers() {
        Mockito.`when`(repository.findByIdentifier(1L, "phone", null, "+8613800138000")).thenReturn(Optional.empty())
        Mockito.`when`(
            repository.insertIdentity(
                Mockito.eq(1L), Mockito.eq("portal"), Mockito.eq("张三"), Mockito.isNull(), Mockito.isNull()
            )
        )
            .thenReturn(IamIdentityRecord(9L, "u-9", "portal", "张三", null, true))

        val reg = service.register(SCOPE, IdentityDraft("张三", List.of(PHONE, UNIONID)))

        assertThat(reg.created()).isTrue()
        assertThat(reg.identity().identityUuid()).isEqualTo("u-9")
        Mockito.verify(repository).insertIdentifier(9L, 1L, "phone", null, "+8613800138000")
        Mockito.verify(repository).insertIdentifier(9L, 1L, "external_subject", null, "union-1")
    }

    @Test
    fun register_is_idempotent_when_identifier_hits_existing() {
        Mockito.`when`(repository.findByIdentifier(1L, "phone", null, "+8613800138000"))
            .thenReturn(Optional.of(IamIdentityRecord(7L, "u-7", "portal", "既有", null, true)))
        Mockito.`when`(repository.lockIdentity(1L, "u-7"))
            .thenReturn(Optional.of(IamIdentityRecord(7L, "u-7", "portal", "既有", null, true)))
        Mockito.`when`(repository.insertIdentifier(7L, 1L, "phone", null, "+8613800138000")).thenReturn(false)

        val reg = service.register(SCOPE, IdentityDraft("张三", List.of(PHONE)))

        assertThat(reg.created()).isFalse()
        assertThat(reg.identity().identityUuid()).isEqualTo("u-7")
        assertThat(reg.newlyLinked()).isEmpty()
        Mockito.verify(repository, Mockito.never()).insertIdentity(any(), any(), any(), any(), any())
        Mockito.verify(repository).insertIdentifier(7L, 1L, "phone", null, "+8613800138000")
    }

    @Test
    fun register_backfills_display_name_only_when_absent() {
        Mockito.`when`(repository.findByIdentifier(1L, "phone", null, "+8613800138000"))
            .thenReturn(Optional.of(IamIdentityRecord(7L, "u-7", "portal", null, null, true)))
        Mockito.`when`(repository.lockIdentity(1L, "u-7"))
            .thenReturn(Optional.of(IamIdentityRecord(7L, "u-7", "portal", null, null, true)))

        service.register(SCOPE, IdentityDraft("张三", List.of(PHONE)))

        Mockito.verify(repository).updateDisplayNameIfAbsent(7L, "张三")
    }

    @Test
    fun register_does_not_overwrite_existing_display_name() {
        Mockito.`when`(repository.findByIdentifier(1L, "phone", null, "+8613800138000"))
            .thenReturn(Optional.of(IamIdentityRecord(7L, "u-7", "portal", "既有名", null, true)))
        Mockito.`when`(repository.lockIdentity(1L, "u-7"))
            .thenReturn(Optional.of(IamIdentityRecord(7L, "u-7", "portal", "既有名", null, true)))

        service.register(SCOPE, IdentityDraft("新名字", List.of(PHONE)))

        Mockito.verify(repository, Mockito.never()).updateDisplayNameIfAbsent(any(), any())
    }

    @Test
    fun linkIdentifier_rejects_identifier_owned_by_other_identity() {
        Mockito.`when`(repository.lockIdentity(1L, "u-7"))
            .thenReturn(Optional.of(IamIdentityRecord(7L, "u-7", "portal", null, null, true)))
        Mockito.`when`(repository.findByIdentifier(1L, "external_subject", null, "union-1"))
            .thenReturn(Optional.of(IamIdentityRecord(8L, "u-8", "portal", null, null, true)))

        assertThatThrownBy { service.linkIdentifier(SCOPE, IdentityRef("u-7"), UNIONID) }
            .isInstanceOf(IllegalStateException::class.java)
            // 等保：异常消息只留 owner uuid 与标识 type，不带标识值原文
            .hasMessageContaining("identity u-8")
            .hasMessageContaining("external_subject")
            .hasMessageNotContaining("union-1")
    }

    @Test
    fun merge_moves_identifiers_backfills_and_deactivates_from() {
        Mockito.`when`(repository.findIdentityByUuid(1L, "u-7"))
            .thenReturn(Optional.of(IamIdentityRecord(7L, "u-7", "portal", "留", null, true)))
        Mockito.`when`(repository.findIdentityByUuid(1L, "u-8"))
            .thenReturn(Optional.of(IamIdentityRecord(8L, "u-8", "portal", "被并方", null, true)))
        Mockito.`when`(repository.lockIdentity(1L, "u-8"))
            .thenReturn(Optional.of(IamIdentityRecord(8L, "u-8", "portal", "被并方", null, true)))
        Mockito.`when`(repository.lockIdentity(1L, "u-7"))
            .thenReturn(Optional.of(IamIdentityRecord(7L, "u-7", "portal", "留", null, true)))
        Mockito.`when`(repository.findIdentity(7L))
            .thenReturn(Optional.of(IamIdentityRecord(7L, "u-7", "portal", "留", null, true)))

        val result = service.merge(SCOPE, "u-7", "u-8")

        assertThat(result.identityUuid()).isEqualTo("u-7")
        Mockito.verify(repository).moveIdentifiers(8L, 7L)
        Mockito.verify(repository).updateDisplayNameIfAbsent(7L, "被并方")
        Mockito.verify(repository).retireIdentity(8L)
    }
}
