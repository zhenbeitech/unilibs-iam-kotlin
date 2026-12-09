package tech.zhenbei.unilibs.iam.menu

/**
 * 菜单树节点：扁平目录行按 parentCode 组装出的层级投影。
 *
 * <p>[build] 宽松组装：parentCode 指向的父行不在入参集合时该行按顶级挂载（不丢行）；
 * 子项顺序跟随入参行序（目录序 = 存储序 (order, code)，投影不重排）。
 */
class MenuTree(
    node: MenuDefinition,
    children: List<MenuTree>,
) {
    val node: MenuDefinition = node

    val children: List<MenuTree> = children.toList()

    fun node(): MenuDefinition = node

    fun children(): List<MenuTree> = children

    override fun equals(other: Any?): Boolean = other is MenuTree && node == other.node && children == other.children

    override fun hashCode(): Int =
        arrayOf<Any?>(node, children).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String = "MenuTree[node=$node, children=$children]"

    companion object {

        /** 扁平行 → 顶级节点列表（含各自子树）。 */
        @JvmStatic
        fun build(definitions: List<MenuDefinition>): List<MenuTree> {
            val byParent = definitions.groupBy { it.parentCode }

            fun subtreeOf(row: MenuDefinition): MenuTree =
                MenuTree(row, (byParent[row.code] ?: emptyList()).map { subtreeOf(it) })

            return (byParent[null] ?: emptyList()).map { subtreeOf(it) } +
                    definitions.filter { it.parentCode != null && byParent[it.parentCode] == null }
                        .map { subtreeOf(it) }
        }
    }
}
