package tech.zhenbei.unilibs.iam.menu.contract

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.iam.menu.*
import java.math.BigDecimal

/**
 * 菜单目录能力供应方 TCK：local 与外部 IAM 供应方
 * 继承本基座、用同一组目录向量跑绿 = 行为等价达标。
 *
 * <p>实现方契约：[plant] 先落目录行，[newService] 后建服务（顺序由基座固定）；
 * 向量覆盖三轴门（状态/权限码/能力键）、下发类型门、空组与连带修剪、管理面三态
 * 权限码更新与写后立即可见纪律。
 */
abstract class MenuCatalogServiceContractTestBase {

    protected val ALL_CODES = setOf("p:secret", "p:none")

    protected val ALL_CAPS = setOf("wecom")

    protected lateinit var service: MenuCatalogService

    @BeforeEach
    fun setUpService() {
        plant(catalogRows())
        service = newService()
    }

    /** 落目录行（供应方自有存储/远端）。 */
    protected abstract fun plant(rows: List<MenuDefinition>)

    /** 建被测服务（plant 之后调用）。 */
    protected abstract fun newService(): MenuCatalogService

    @Test
    fun visibleIssuesIssuableRowsGatedByThreeAxes() {
        val codes = service().visible(ALL_CODES, ALL_CAPS).map { it.code }

        assertThat(codes).containsExactly("g-a", "a-1", "a-2", "g-b", "b-1", "g-c", "c-1")
    }

    @Test
    fun permissionGateDropsUngatedHolderLeaf() {
        val codes = service().visible(emptySet(), ALL_CAPS).map { it.code }

        assertThat(codes).containsExactly("g-a", "a-1", "g-b", "b-1")
    }

    @Test
    fun gatedGroupPrunesItsSurvivingChildren() {
        // g-c 挂 p:none 而主体未持码：组被门掉 → 本身无门的 c-1 连带消失
        val codes = service().visible(setOf("p:secret"), ALL_CAPS).map { it.code }

        assertThat(codes).doesNotContain("g-c", "c-1")
    }

    @Test
    fun capabilityGateHidesGroupAndLeaves() {
        val codes = service().visible(ALL_CODES, emptySet()).map { it.code }

        assertThat(codes).doesNotContain("g-b", "b-1", "b-2")
    }

    @Test
    fun disabledButtonAndEmbeddedRowsNeverIssue() {
        val codes = service().visible(ALL_CODES, ALL_CAPS).map { it.code }

        assertThat(codes).doesNotContain("b-2", "a-btn", "a-emb")
    }

    @Test
    fun catalogDefaultsToFullManagementViewInStorageOrder() {
        val rows = service().catalog()

        assertThat(rows.map { it.code }).containsExactly(
            "g-a", "a-1", "a-2", "a-btn", "a-emb", "g-b", "b-1", "b-2", "g-c", "c-1",
        )
        assertThat(rows.first { it.code == "b-2" }.enabled).isFalse()
    }

    @Test
    fun catalogQueryFiltersByType() {
        assertThat(service().catalog(tech.zhenbei.unilibs.iam.menu.MenuQuery.ofType(MenuType.CATALOG)).map { it.code })
            .containsExactly("g-a", "g-b", "g-c")
    }

    @Test
    fun updateManagedRoundTripsStateOrderAndRule() {
        val updated = service().updateManaged(
            MenuManagedUpdate("a-1", enabled = false, order = BigDecimal("99"), permissionCode = "p:x"),
        )

        assertThat(updated.enabled).isFalse()

        val updatedOrder = requireNotNull(updated.order)
        assertThat(updatedOrder.compareTo(BigDecimal("99"))).isZero()
        assertThat(updated.permissionCode).isEqualTo("p:x")

        // 写后立即可见：停用 a-1 + 空码主体 → a-2 也不可见 → g-a 整组空组修剪
        val codes = service().visible(emptySet(), ALL_CAPS).map { it.code }
        assertThat(codes).containsExactly("g-b", "b-1")

        // 未动的行不受影响：持 p:secret 主体仍见 g-a/a-2
        assertThat(service().visible(setOf("p:secret"), ALL_CAPS).map { it.code }).contains("g-a", "a-2")
    }

    @Test
    fun updateManagedClearPermissionCodeReopensRow() {
        service().updateManaged(MenuManagedUpdate("a-2", clearPermissionCode = true))

        assertThat(service().visible(emptySet(), ALL_CAPS).map { it.code }).contains("a-2")
    }

    @Test
    fun updateManagedUnknownCodeThrowsTypedNotFound() {
        assertThatThrownBy { service().updateManaged(MenuManagedUpdate("nope", enabled = true)) }
            .isInstanceOf(MenuNotFoundException::class.java)
    }

    @Test
    fun treeBuildsParentChildLinksFromVisibleProjection() {
        val tree = MenuTree.build(service().visible(ALL_CODES, ALL_CAPS))

        assertThat(tree.map { it.node.code }).containsExactly("g-a", "g-b", "g-c")
        val groupA = tree.first { it.node.code == "g-a" }
        assertThat(groupA.children.map { it.node.code }).containsExactly("a-1", "a-2")
    }

    protected fun service(): MenuCatalogService = service

    /** 目录向量：三轴 × 类型 × 修剪用例的最小覆盖集。 */
    protected open fun catalogRows(): List<MenuDefinition> = listOf(
        row("g-a", null, "组A", MenuType.CATALOG, enabled = true),
        row("a-1", "g-a", "叶A1", MenuType.MENU, enabled = true),
        row("a-2", "g-a", "叶A2", MenuType.MENU, enabled = true, permissionCode = "p:secret"),
        row("a-btn", "g-a", "按钮", MenuType.BUTTON, enabled = true),
        row("a-emb", "g-a", "嵌入", MenuType.EMBEDDED, enabled = true),
        row("g-b", null, "组B", MenuType.CATALOG, enabled = true, capabilityKey = "wecom"),
        row("b-1", "g-b", "叶B1", MenuType.MENU, enabled = true),
        row("b-2", "g-b", "叶B2", MenuType.MENU, enabled = false),
        row("g-c", null, "组C", MenuType.CATALOG, enabled = true, permissionCode = "p:none"),
        row("c-1", "g-c", "叶C1", MenuType.MENU, enabled = true),
    )

    private fun row(
        code: String,
        parentCode: String?,
        label: String,
        type: MenuType,
        enabled: Boolean,
        permissionCode: String? = null,
        capabilityKey: String? = null,
    ): MenuDefinition = MenuDefinition(
        code, parentCode, label, null, null, null, null, type, enabled, permissionCode, capabilityKey,
    )
}
