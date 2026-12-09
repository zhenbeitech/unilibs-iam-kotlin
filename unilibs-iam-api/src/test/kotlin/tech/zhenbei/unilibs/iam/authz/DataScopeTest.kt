package tech.zhenbei.unilibs.iam.authz

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import tools.jackson.core.JacksonException
import tools.jackson.databind.ObjectMapper

/**
 * 数据范围语义：标准范围聚合取最宽口径；缺失或未知权限拒绝处理。
 * §五.5 枚举小写定标：出网/落库小写 code，入网 fromCode 严格
 * （小写 code 优先、旧大写枚举名兜底迁移窗口、未知 → 400）。
 */
class DataScopeTest {

    @Test
    fun mostPermissive_takes_widest_scope() {
        assertThat(DataScope.mostPermissive(listOf(DataScope.SELF, DataScope.DEPT_AND_SUB)))
            .isEqualTo(DataScope.DEPT_AND_SUB)
        assertThat(DataScope.mostPermissive(listOf(DataScope.DEPT, DataScope.ALL)))
            .isEqualTo(DataScope.ALL)
    }

    @Test
    fun mostPermissive_rejects_null_grants_and_absent_collections() {
        assertThatThrownBy { DataScope.mostPermissive(listOf(DataScope.SELF, null)) }
            .isInstanceOf(PermissionSourceUnavailable::class.java)
        assertThatThrownBy { DataScope.mostPermissive(emptyList()) }
            .isInstanceOf(PermissionSourceUnavailable::class.java)
        assertThatThrownBy { DataScope.mostPermissive(null) }
            .isInstanceOf(PermissionSourceUnavailable::class.java)
    }

    @Test
    fun fromName_is_lenient() {
        assertThat(DataScope.fromName("self")).isEqualTo(DataScope.SELF)
        assertThat(DataScope.fromName(" ALL ")).isEqualTo(DataScope.ALL)
        assertThatThrownBy { DataScope.fromName("no-such") }
            .isInstanceOf(PermissionSourceUnavailable::class.java)
        assertThatThrownBy { DataScope.fromName(null) }
            .isInstanceOf(PermissionSourceUnavailable::class.java)
        assertThatThrownBy { DataScope.fromName("") }
            .isInstanceOf(PermissionSourceUnavailable::class.java)
    }

    @Test
    fun code_is_lowercase() {
        assertThat(DataScope.ALL.code).isEqualTo("all")
        assertThat(DataScope.DEPT_AND_SUB.code).isEqualTo("dept_and_sub")
        assertThat(DataScope.DEPT.code).isEqualTo("dept")
        assertThat(DataScope.SELF.code).isEqualTo("self")
    }

    @Test
    fun fromCode_resolves_lowercase_and_legacy_uppercase_window() {
        assertThat(DataScope.fromCode("self")).isEqualTo(DataScope.SELF)
        assertThat(DataScope.fromCode("dept_and_sub")).isEqualTo(DataScope.DEPT_AND_SUB)
        assertThat(DataScope.fromCode("all")).isEqualTo(DataScope.ALL)
        // §十二.1 迁移窗口：旧大写枚举名兜底
        assertThat(DataScope.fromCode("SELF")).isEqualTo(DataScope.SELF)
        assertThat(DataScope.fromCode("DEPT_AND_SUB")).isEqualTo(DataScope.DEPT_AND_SUB)
        assertThat(DataScope.fromCode(null)).isNull()
    }

    @Test
    fun fromCode_is_strict_on_unknown_mixed_case_and_blank() {
        assertThatThrownBy { DataScope.fromCode("nope") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("nope")
        assertThatThrownBy { DataScope.fromCode("Self") }
            .isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { DataScope.fromCode("") }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun json_wire_format_is_lowercase_code() {
        val mapper = ObjectMapper()

        assertThat(mapper.writeValueAsString(DataScope.SELF)).isEqualTo("\"self\"")
        assertThat(mapper.writeValueAsString(DataScope.DEPT_AND_SUB)).isEqualTo("\"dept_and_sub\"")

        assertThat(mapper.readValue("\"dept\"", DataScope::class.java)).isEqualTo(DataScope.DEPT)
        assertThat(mapper.readValue("\"SELF\"", DataScope::class.java)).isEqualTo(DataScope.SELF)
        assertThat(mapper.readValue("null", DataScope::class.java)).isNull()

        // 未知 code → 反序列化失败（HTTP 边界经 advice 转 400）
        assertThatThrownBy { mapper.readValue("\"nope\"", DataScope::class.java) }
            .isInstanceOf(JacksonException::class.java)
    }
}
