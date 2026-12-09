package tech.zhenbei.unilibs.iam.identity.persistence

import java.util.*

/**
 * registry 专用持久化端口：身份与标识的读写，不含登录/凭据语义（那在 authn 侧的
 * credential repository）。匹配键由租户、类型、scope 和规范化值构成。
 * 目录读（IdentityDirectoryService 的承接查询）同表同形状，也走本端口。
 */
interface IamIdentityRegistryRepository {
    fun supportsExactUnlink(): Boolean = false
    fun supportsProfilePatch(): Boolean = false


    @JvmRecord
    data class IamIdentityRecord(
        val id: Long?,
        val uuid: String?,
        val space: String?,
        val displayName: String?,
        val profile: Map<String, String>?,
        val active: Boolean,
        val retired: Boolean
    ) {
        constructor(
            id: Long?,
            uuid: String?,
            space: String?,
            displayName: String?,
            profile: Map<String, String>?,
            active: Boolean
        ) : this(
            id, uuid, space, displayName, profile, active, false
        )
    }

    /** 按 uuid 查身份行（uuid 全局唯一；等保 uuid 锚点下 IdentityRef 寻址入口）。 */
    fun findIdentityByUuid(enterpriseId: Long?, uuid: String?): java.util.Optional<IamIdentityRecord>

    fun insertIdentity(
        enterpriseId: Long?,
        space: String?,
        displayName: String?,
        profile: Map<String, String>?
    ): IamIdentityRecord {
        // 4 参便捷形态 = 不指定 uuid（由宿主生成）
        return insertIdentity(enterpriseId, space, displayName, profile, null)
    }

    /**
     * 建档时指定 uuid（等保：外部 IAM 模式权威侧命中复用——external_id 即原 identity
     * uuid，投影换库重建后按权威侧账号收养，跨系统键不换）；null = 照旧生成。
     */
    fun insertIdentity(
        enterpriseId: Long?, space: String?, displayName: String?, profile: Map<String, String>?,
        preferredUuid: String?
    ): IamIdentityRecord

    /**
     * 标识行（无 id/企业列回读口径；identifiersOf 用）。
     */
    @JvmRecord
    data class IdentifierRecord(
        val type: String?,
        val scopeRef: String?,
        val value: String?
    )

    /**
     * 企业域内某 identity 名下全部标识（标识行带 enterprise_id，跨企业身份返回空）。
     */
    fun listIdentifiers(enterpriseId: Long?, identityId: Long?): List<IdentifierRecord>

    fun findIdentity(identityId: Long?): Optional<IamIdentityRecord>

    fun findByIdentifier(
        enterpriseId: Long?,
        type: String?,
        scopeRef: String?,
        value: String?
    ): Optional<IamIdentityRecord>

    /**
     * 目录读：按空间列企业内 identity（activeOnly 过滤离任/停用）。
     */
    fun findBySpace(enterpriseId: Long?, space: String?, activeOnly: Boolean): List<IamIdentityRecord>

    /**
     * 目录读：企业域内按对外 uuid 批量取 identity。
     */
    fun findByIdentityUuids(enterpriseId: Long?, uuids: Collection<String?>?): List<IamIdentityRecord>

    /**
     * 目录读：企业域内批量取 identity；缺行与归属他企业的行不出现在结果里。
     */
    fun findByIdentityIds(enterpriseId: Long?, identityIds: Collection<Long?>?): List<IamIdentityRecord>

    /**
     * 挂载前锁定主体并拒绝退休/租户不符；与 retire 使用同一聚合锁。
     * 幂等挂标识：同 identity 已持有则 no-op（返回 false）；被他 identity 占用抛
     * IllegalStateException；新挂成功返回 true。
     */
    fun insertIdentifier(
        identityId: Long?,
        enterpriseId: Long?,
        type: String?,
        scopeRef: String?,
        value: String?
    ): Boolean

    /**
     * merge 用：按稳定顺序锁住两主体，拒绝退休主体与不同租户/空间；from 名下标识全部改挂 to。
     * 锁保持至命令完成；与标识插入/退休竞争时不能产生复活或遗漏。
     */
    fun moveIdentifiers(fromIdentityId: Long?, toIdentityId: Long?)

    /**
     * 仅 display_name 为空时写入（档案"仅空缺回填"语义的持久层落点）。
     */
    fun updateDisplayNameIfAbsent(identityId: Long?, displayName: String?)

    /**
     * 档案覆盖写：display_name 与 profile profile 按入参整体覆盖（null 字段不动）。
     */
    fun updateProfile(identityId: Long?, displayName: String?, profile: Map<String, String>?)

    /**
     * 档案属性仅空缺键回填（register 归一路径）：existing profile ∪ 入参缺失键。
     */
    fun updateProfileIfAbsent(identityId: Long?, profile: Map<String, String>?)

    /**
     * 退休：active=false + 删除该 identity 全部标识（下次 register 视为新建）。
     */
    fun retireIdentity(identityId: Long?)

    fun deactivateIdentity(identityId: Long?)

    /**
     * 激活（与 deactivateIdentity 对称；管理面生命周期开关）。
     * 已退休身份是不可逆终态，适配器必须拒绝激活。
     */
    fun activateIdentity(identityId: Long?)

    /**
     * 摘除某 identity 名下某类型全部标识（企业域内）；无该类型标识时 no-op。
     */
    /** Exact deletion, inside the caller command transaction. */
    fun deleteIdentifier(enterpriseId: Long?, identityId: Long?, type: String?, scopeRef: String?, value: String?) {
        throw tech.zhenbei.unilibs.iam.capability.CapabilityNotSupportedException("Exact identifier unlink")
    }

    /** Required aggregate lock, held until command completion; return fresh lifecycle/profile state. */
    fun lockIdentity(enterpriseId: Long?, uuid: String?): Optional<IamIdentityRecord>

    fun deleteIdentifiersOfType(enterpriseId: Long?, identityId: Long?, type: String?)
}
