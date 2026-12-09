package tech.zhenbei.unilibs.iam.identity.domain

import com.fasterxml.jackson.annotation.JsonCreator
import java.beans.ConstructorProperties

@JvmSuppressWildcards
class IdentityTagTerm @JsonCreator @ConstructorProperties(
    "id",
    "uuid",
    "name",
    "category",
    "parentUuid",
    "sort",
    "status"
) constructor(
    id: Long?,
    uuid: String?,
    name: String?,
    category: String?,
    parentUuid: String?,
    sort: Int?,
    status: String?
) {
    init {
        require(id != null && !uuid.isNullOrBlank() && !name.isNullOrBlank()) { "id/uuid/name 必填" }
    }

    val id: Long? = id
    val uuid: String? = uuid
    val name: String? = name
    val category: String? = category
    val parentUuid: String? = parentUuid
    val sort: Int? = sort
    val status: String? = status

    fun id(): Long? = id
    fun uuid(): String? = uuid
    fun name(): String? = name
    fun category(): String? = category
    fun parentUuid(): String? = parentUuid
    fun sort(): Int? = sort
    fun status(): String? = status

    override fun equals(other: Any?): Boolean = other is IdentityTagTerm &&
            id == other.id && uuid == other.uuid && name == other.name && category == other.category && parentUuid == other.parentUuid && sort == other.sort && status == other.status

    override fun hashCode(): Int = arrayOf<Any?>(
        id,
        uuid,
        name,
        category,
        parentUuid,
        sort,
        status
    ).fold(0) { hash, value -> 31 * hash + (value?.hashCode() ?: 0) }

    override fun toString(): String =
        "IdentityTagTerm[id=$id, uuid=$uuid, name=$name, category=$category, parentUuid=$parentUuid, sort=$sort, status=$status]"
}
