rootProject.name = "unilibs-iam"

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

// 本仓 2026-10-07 自 unilibs-kotlin 拆出为独立仓库。
// 当前发布三个叶子制品：统一 api 与 local 的 biz/starter（2026-10-23 local-api 并入 api）。
//
// 版本目录不自持拷贝：导入家族主仓发布的 unilibs-version-catalog（内容即 unilibs-kotlin
// 根目录的 gradle/libs.versions.toml 原文），家族版本号只在主仓维护。
// 家族升版本流程：unilibs-kotlin 改 unilibs 键并发布（BOM + 目录）→ 本仓改下行目录版本。
//
// 家族本地仓路径：与根构建脚本同一条优先级链
// （gradle.properties maven.repo.local → 环境变量 MAVEN_USER_HOME → system property → 默认 ~/.m2）。
val configuredMavenRepoLocal = providers.gradleProperty("maven.repo.local").orNull
val configuredMavenUserHome = providers.environmentVariable("MAVEN_USER_HOME").orNull
val defaultMavenLocalRepo = "${System.getProperty("user.home")}/.m2/repository"
val effectiveMavenLocalRepo = configuredMavenRepoLocal
    ?: configuredMavenUserHome?.let { "$it/repository" }
    ?: System.getProperty("maven.repo.local")
    ?: defaultMavenLocalRepo

// 家族目录版本：家族升版本时本仓唯一要改的行（见上方流程）。
val familyCatalogVersion = "5.4.0"

dependencyResolutionManagement {
    // 默认 RepositoriesMode.PREFER_PROJECT：模块依赖解析仍以根构建脚本配置的仓库为准
    // （含 spring milestone 等）；这里的仓库主要服务版本目录制品 unilibs-version-catalog 的解析。
    repositories {
        maven {
            name = "unilibsFamilyLocal"
            url = uri(effectiveMavenLocalRepo)
            content { includeGroup("tech.zhenbei") }
        }
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            // 优先导入已发布的目录制品；本地仓还没有该发布件时（冷启动/新机器），
            // 回退到家族主仓同级 toml 原文——发布件内容即该文件，两者完全一致，
            // 本仓不做任何手工发布也能配置（含被主仓条件复合构建包含的场景，2026-10-07）。
            val publishedCatalogPom = file(
                "$effectiveMavenLocalRepo/tech/zhenbei/unilibs-version-catalog/" +
                        "$familyCatalogVersion/unilibs-version-catalog-$familyCatalogVersion.pom"
            )
            if (publishedCatalogPom.exists()) {
                from("tech.zhenbei:unilibs-version-catalog:$familyCatalogVersion")
            } else {
                println("ℹ️ 未找到 unilibs-version-catalog:$familyCatalogVersion 发布件，回退导入 ../unilibs-kotlin/gradle/libs.versions.toml")
                from(files("../unilibs-kotlin/gradle/libs.versions.toml"))
            }
        }
    }
}

include("unilibs-iam-api")
include("unilibs-iam-local")
// Flat project identities preserve Maven artifact names; files are grouped under local.
listOf("biz", "spring-boot-starter").forEach { suffix ->
    val module = "unilibs-iam-local-$suffix"
    include(module)
    project(":$module").projectDir = file("unilibs-iam-local/$module")
}

// -----------------------------------------------------------------------------
// 家族冷启动源码直连（2026-10-07，与主仓 settings 对称）
// -----------------------------------------------------------------------------
// BOM/common/mybatis/redis 任一家族发布件缺失且主仓在同级时，借用主仓四个工程
// （projectDir 重定向到 ../unilibs-kotlin 对应模块目录，Gradle 原生允许项目目录
// 在根目录之外），根脚本再把坐标依赖改写到借用工程——本仓从零 clone 后无需
// 任何预发布即可 build。借用只取模块目录，不触发主仓 settings，无环可成。
// 发布件齐全时机制静默退场，解析行为与拆仓设计完全一致。
fun familyArtifactExists(name: String) =
    file("$effectiveMavenLocalRepo/tech/zhenbei/$name/$familyCatalogVersion").exists()

if (gradle.parent == null && file("../unilibs-kotlin").exists() && listOf(
        "unilibs-dependencies",
        "unilibs-common",


        ).any { !familyArtifactExists(it) }
) {
    println("🔗 家族发布件缺失，借用主仓工程（BOM/common/mybatis/redis）: ../unilibs-kotlin")
    include(
        "unilibs-dependencies",
        "unilibs-common",
        "unilibs-mybatis-spring-boot-starter",
        "unilibs-redis-spring-boot-starter"
    )
    project(":unilibs-dependencies").projectDir = file("../unilibs-kotlin/unilibs-dependencies")
    project(":unilibs-common").projectDir = file("../unilibs-kotlin/unilibs-common")
    project(":unilibs-mybatis-spring-boot-starter").projectDir =
        file("../unilibs-kotlin/unilibs-mybatis-spring-boot-starter")
    project(":unilibs-redis-spring-boot-starter").projectDir =
        file("../unilibs-kotlin/unilibs-redis-spring-boot-starter")
    // 根脚本以同一条件重算并接线（构建内文件状态不变，两处判定天然一致）
}

