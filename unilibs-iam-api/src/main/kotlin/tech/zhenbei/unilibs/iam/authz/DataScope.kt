package tech.zhenbei.unilibs.iam.authz

import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonValue
import java.util.*

/** Standard scope vocabulary. Custom grants require a node set and are evaluated as a union. */
@JvmSuppressWildcards
enum class DataScope(@get:JsonValue val code: String, private val rank: Int) {

    ALL("all", 0),
    DEPT_AND_SUB("dept_and_sub", 10),
    DEPT("dept", 20),
    SELF("self", 30),
    CUSTOM("custom", -1);


    fun code(): String = code


    companion object {

        @JvmStatic
        @JsonCreator
        fun fromCode(code: String?): DataScope? {
            if (code == null) return null
            for (value in entries) if (value.code == code) return value
            return DataScope.valueOf(code)
        }

        /** Only nested standard scopes can be reduced to one scope. CUSTOM must use grant union. */
        @JvmStatic
        fun mostPermissive(scopes: Collection<DataScope?>?): DataScope {
            if (scopes == null || scopes.isEmpty() || scopes.any { it == null }) {
                throw PermissionSourceUnavailable("Data scope grants are absent")
            }
            if (scopes.contains(ALL)) return ALL
            val custom = scopes.contains(CUSTOM)
            if (custom && scopes.any { it !== CUSTOM }) {
                throw PermissionSourceUnavailable("Custom scopes require evaluation of the full grant union")
            }
            if (custom) return CUSTOM
            return scopes.filterNotNull().minByOrNull { it.rank }
                ?: throw NoSuchElementException("No value present")
        }

        /** Persisted values are strict. Legacy migration policy belongs to the host. */
        @JvmStatic
        fun fromName(name: String?): DataScope {
            if (name.isNullOrBlank()) throw PermissionSourceUnavailable("Data scope is absent")
            try {
                return DataScope.valueOf(name.trim().uppercase(Locale.ROOT))
            } catch (ex: IllegalArgumentException) {
                throw PermissionSourceUnavailable("Unknown data scope", ex)
            }
        }
    }
}
