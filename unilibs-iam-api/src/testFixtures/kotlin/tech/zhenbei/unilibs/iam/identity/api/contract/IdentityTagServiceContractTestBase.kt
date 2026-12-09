package tech.zhenbei.unilibs.iam.identity.contract

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.iam.identity.domain.IdentityTagTermDraft
import tech.zhenbei.unilibs.iam.identity.service.IdentityTagService

/** Provider equivalence for tenant-isolated person tags and independent source buckets. */
abstract class IdentityTagServiceContractTestBase {
    @JvmField
    protected val ENTERPRISE = 7L
    @JvmField
    protected val IDENTITY_A = "uuid-identity-a"
    @JvmField
    protected val IDENTITY_B = "uuid-identity-b"
    private lateinit var identityTags: IdentityTagService

    @BeforeEach
    fun setUpService() {
        identityTags = newService()
    }

    protected abstract fun newService(): IdentityTagService
    protected fun service(): IdentityTagService = identityTags

    @Test
    fun createTermThenResolveRoundTrips() {
        val group = service().createTerm(ENTERPRISE, IdentityTagTermDraft.group("性别", 0))
        val tag = service().createTerm(ENTERPRISE, IdentityTagTermDraft.tag(group, "女", 1))
        assertThat(service().resolveTermId(ENTERPRISE, group)).isNotNull()
        assertThat(service().resolveTermId(ENTERPRISE, tag)).isNotNull()
        assertThat(service().listTerms(ENTERPRISE).map { it.name() }).contains("性别", "女")
    }

    @Test
    fun tagLeafRequiresParent() {
        assertThatThrownBy {
            IdentityTagTermDraft.tag(
                null,
                "孤儿",
                0
            )
        }.isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun bindIsIdempotentAndListActiveFiltersUnbound() {
        val term = termOf("VIP")
        service().bind(ENTERPRISE, IDENTITY_A, "local", listOf(term))
        service().bind(ENTERPRISE, IDENTITY_A, "local", listOf(term))
        assertThat(service().listActiveBindings(ENTERPRISE, IDENTITY_A)).hasSize(1).allSatisfy { binding ->
            assertThat(binding.termId()).isEqualTo(term)
            assertThat(binding.source()).isEqualTo("local")
        }
        service().unbind(ENTERPRISE, IDENTITY_A, listOf(term))
        assertThat(service().listActiveBindings(ENTERPRISE, IDENTITY_A)).isEmpty()
    }

    @Test
    fun replaceBySourceOnlyTouchesItsOwnBucket() {
        val vip = termOf("VIP")
        val hot = termOf("HOT")
        val cool = termOf("COOL")
        service().bind(ENTERPRISE, IDENTITY_A, "source-a", listOf(vip))
        service().replaceBySource(ENTERPRISE, IDENTITY_A, "local", listOf(hot))
        assertThat(service().listActiveBindings(ENTERPRISE, IDENTITY_A).map { it.termId() }).containsExactlyInAnyOrder(
            vip,
            hot
        )
        service().replaceBySource(ENTERPRISE, IDENTITY_A, "local", listOf(cool))
        assertThat(service().listActiveBindings(ENTERPRISE, IDENTITY_A).map { it.termId() }).containsExactlyInAnyOrder(
            vip,
            cool
        )
        assertThat(service().listActiveBindings(ENTERPRISE, IDENTITY_A).filter { it.source() == "source-a" }
            .map { it.termId() })
            .containsExactly(vip)
    }

    @Test
    fun listActiveBindingsByTermsFansOutForReplicaSync() {
        val vip = termOf("VIP")
        val hot = termOf("HOT")
        service().bind(ENTERPRISE, IDENTITY_A, "local", listOf(vip, hot))
        service().bind(ENTERPRISE, IDENTITY_B, "source-a", listOf(vip))
        assertThat(service().listActiveBindingsByTerms(ENTERPRISE, listOf(vip)).map { it.identityUuid() })
            .containsExactlyInAnyOrder(IDENTITY_A, IDENTITY_B)
        assertThat(
            service().listActiveBindingsByTerms(ENTERPRISE, listOf(hot)).map { it.identityUuid() }).containsExactly(
            IDENTITY_A
        )
    }

    @Test
    fun enterprisesAreIsolated() {
        val term = termOf("VIP")
        service().bind(ENTERPRISE, IDENTITY_A, "local", listOf(term))
        assertThat(service().listActiveBindings(999L, IDENTITY_A)).isEmpty()
        assertThat(service().listActiveBindingsByTerms(999L, listOf(term))).isEmpty()
    }

    private fun termOf(name: String): Long {
        val group = service().createTerm(ENTERPRISE, IdentityTagTermDraft.group("组-$name", 0))
        val tag = service().createTerm(ENTERPRISE, IdentityTagTermDraft.tag(group, name, 0))
        return service().resolveTermId(ENTERPRISE, tag)
    }
}
