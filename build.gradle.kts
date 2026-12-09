import org.jetbrains.kotlin.gradle.dsl.JvmDefaultMode
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

// -----------------------------------------------------------------------------
// 本仓 2026-10-07 自 unilibs-kotlin 拆出为独立仓库（仿 unilibs-dsl 先例）。
// 约定与 unilibs-kotlin 根脚本保持一致，仅两处因拆仓而变：
//   1. 家族 BOM：原 project(":unilibs-dependencies") → 已发布坐标 libs.unilibs.dependencies
//   2. 家族仓库：unilibs-common 等家族制品不在 Maven Central，恒从本地家族仓解析
// Maven 坐标 / 版本 / POM 元数据 / publishAllToMavenLocal 流程全部不变。
// -----------------------------------------------------------------------------

// 根工程统一元信息：所有子模块继承这里的 group / version，发布坐标保持一致。
group = "tech.zhenbei"
version = libs.versions.unilibs.get()

// Java 版本策略：JDK 25 编译，产物兼容 JDK 21+（与 unilibs-kotlin 一致）
val targetJavaVersion = libs.versions.javaversion.get().toInt()
val toolchainJavaVersion = libs.versions.javaToolchain.get().toInt()

// -----------------------------------------------------------------------------
// Maven 本地仓库策略（与 unilibs-kotlin 根脚本同逻辑）
// -----------------------------------------------------------------------------
// 按以下优先级确定 Maven 本地仓库路径：
// 1. gradle.properties 中的 maven.repo.local
// 2. 环境变量 MAVEN_USER_HOME/repository
// 3. JVM system property: maven.repo.local
// 4. 默认 ~/.m2/repository
// publishToMavenLocal 实际读取 JVM system property，在构建初始化阶段统一写回，
// 确保发布路径与解析路径一致。
val configuredMavenRepoLocal = providers.gradleProperty("maven.repo.local").orNull
val configuredMavenUserHome = providers.environmentVariable("MAVEN_USER_HOME").orNull
val defaultMavenLocalRepo = "${System.getProperty("user.home")}/.m2/repository"
val effectiveMavenLocalRepo = configuredMavenRepoLocal
    ?: configuredMavenUserHome?.let { "$it/repository" }
    ?: System.getProperty("maven.repo.local")
    ?: defaultMavenLocalRepo

System.setProperty("maven.repo.local", effectiveMavenLocalRepo)

// 家族冷启动源码直连标记（判定与借用工程并入见 settings.gradle.kts 尾部；
// 此处以同一条件重算——构建内文件状态不变，两处判定天然一致）
val familyColdSource = gradle.parent == null && file("../unilibs-kotlin").exists() && listOf(
    "unilibs-dependencies",
    "unilibs-common",


    ).any { !file("$effectiveMavenLocalRepo/tech/zhenbei/$it/${libs.versions.unilibs.get()}").exists() }

// -----------------------------------------------------------------------------
// 插件版本声明（子模块用 kotlin("jvm") / kotlin("plugin.spring") 等不带 version 引用）
// -----------------------------------------------------------------------------
plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.spring) apply false
    // 借用工程（冷启动源码直连）用到的插件版本一并声明：主仓 mybatis starter 带 jpa
    alias(libs.plugins.kotlin.jpa) apply false
}

// -----------------------------------------------------------------------------
// 仓库配置
// -----------------------------------------------------------------------------
fun Project.configureRepositories() {
    repositories {
        // 家族仓库：unilibs-common / unilibs-dependencies 等家族制品不在 Maven Central，
        // 恒从与 publishAllToMavenLocal 同一个本地仓解析（与老仓的 useMavenLocal 开关不同——
        // 本仓对家族制品没有第二个来源，没有"开关"可言）。将来有内部远程仓后替换此处即可。
        maven {
            name = "unilibsFamilyLocal"
            url = uri(effectiveMavenLocalRepo)
            content { includeGroup("tech.zhenbei") }
        }

        // 主仓库：绝大多数正式依赖都从这里解析。
        mavenCentral()

        // Spring 4.x / AI 等里程碑版本需要这个仓库。
        maven {
            name = "springMilestone"
            url = uri("https://repo.spring.io/milestone")
        }
    }
}

// -----------------------------------------------------------------------------
// allprojects：只做三件事——继承 group、继承 version、配置依赖仓库
// -----------------------------------------------------------------------------
allprojects {
    group = rootProject.group
    version = rootProject.version
    configureRepositories()
}

// -----------------------------------------------------------------------------
// subprojects：统一构建约定（与 unilibs-kotlin 根脚本一致）
// -----------------------------------------------------------------------------
subprojects {
    // ---- Maven 发布 + POM 元数据 ----
    plugins.withId("maven-publish") {
        extensions.configure<PublishingExtension> {
            publications {
                val component = if (plugins.hasPlugin("java-platform")) {
                    components.getByName("javaPlatform")
                } else {
                    components.getByName("java")
                }
                create("maven", MavenPublication::class.java) {
                    from(component)
                    pom {
                        name.set("Unilibs - ${project.name}")
                        description.set(project.description?.takeIf(String::isNotBlank) ?: "Unilibs Library Module")
                        url.set("https://github.com/zhenbeitech/unilibs-iam-kotlin")
                        licenses {
                            license {
                                name.set("Apache License 2.0")
                                url.set("https://www.apache.org/licenses/LICENSE-2.0")
                            }
                        }
                        developers {
                            developer {
                                id.set("zhenbei")
                                name.set("Zhenbei Tech")
                                email.set("dev@zhenbei.tech")
                            }
                        }
                        scm {
                            connection.set("scm:git:git://github.com/zhenbeitech/unilibs-iam-kotlin.git")
                            developerConnection.set("scm:git:ssh://github.com:zhenbeitech/unilibs-iam-kotlin.git")
                            url.set("https://github.com/zhenbeitech/unilibs-iam-kotlin")
                        }
                    }
                }
            }
        }
    }

    // ---- 库模块约定（java-library）----
    plugins.withId("java-library") {
        extensions.configure<org.gradle.api.plugins.JavaPluginExtension> {
            toolchain.languageVersion.set(JavaLanguageVersion.of(toolchainJavaVersion))
            withSourcesJar()
        }
        tasks.withType<JavaCompile>().configureEach {
            options.release.set(targetJavaVersion)
            options.compilerArgs.add("-parameters")
        }
        tasks.withType<AbstractArchiveTask>().configureEach {
            isPreserveFileTimestamps = false
            isReproducibleFileOrder = true
        }

        // 家族 BOM：原为 project(":unilibs-dependencies")；拆仓后改引已发布的家族 BOM。
        // 坐标不变（tech.zhenbei:unilibs-dependencies），版本对齐机制不变。
        // 冷启动源码直连时改用借用工程平台（settings 判定），无需发布件。
        val bom = if (familyColdSource) {
            dependencies.platform(dependencies.project(":unilibs-dependencies"))
        } else {
            dependencies.platform(libs.unilibs.dependencies)
        }
        dependencies.add("implementation", bom)
        dependencies.add("annotationProcessor", bom)
        dependencies.add("compileOnly", bom)

        // testFixtures 的配置不继承 implementation，上面的平台 BOM 不会流入
        // testFixturesCompileClasspath——fixtures 里 version-less 依赖（junit/assertj 及
        // unilibs-common 透传的 spring-*/jackson）会以空版本解析失败（Could not find g:a:.），
        // 故带 java-test-fixtures 的模块在此显式补齐同一平台。
        // （与 unilibs-kotlin 根脚本同款；dsl 仓无此块因其模块不用 testFixtures，
        // iam-api 的 L0 TCK 契约基类在 testFixtures，故本仓必须带。）
        plugins.withId("java-test-fixtures") {
            dependencies.add("testFixturesImplementation", bom)
        }

        // 测试基线
        dependencies.add("testImplementation", "org.jetbrains.kotlin:kotlin-test-junit5")
        dependencies.add("testImplementation", "org.junit.jupiter:junit-jupiter")
        dependencies.add("testImplementation", "org.springframework.boot:spring-boot-starter-test")
        tasks.withType<Test>().configureEach { useJUnitPlatform() }
    }

    // ---- Kotlin 编译参数 ----
    plugins.withId("org.jetbrains.kotlin.jvm") {
        extensions.configure<KotlinJvmProjectExtension> {
            jvmToolchain(toolchainJavaVersion)
            compilerOptions {
                jvmTarget.set(JvmTarget.fromTarget(targetJavaVersion.toString()))
                jvmDefault.set(JvmDefaultMode.NO_COMPATIBILITY)
                freeCompilerArgs.addAll("-Xjsr305=strict", "-java-parameters")
            }
        }
    }

    // ---- Spring Boot starter 自动配置支持（仅 starter 模块）----
    plugins.withId("org.jetbrains.kotlin.plugin.spring") {
        dependencies.add("compileOnly", "org.springframework.boot:spring-boot-autoconfigure")
    }
}

// -----------------------------------------------------------------------------
// 聚合发布任务（与 unilibs-kotlin 一致）：./gradlew publishAllToMavenLocal
// -----------------------------------------------------------------------------
tasks.register("publishAllToMavenLocal") {
    group = "publishing"
    dependsOn(subprojects.flatMap { it.tasks.withType<PublishToMavenLocal>().toList() })
}

// -----------------------------------------------------------------------------
// 家族冷启动源码直连接线（判定见 settings.gradle.kts 尾部）
// -----------------------------------------------------------------------------
// 模块坐标依赖（libs.unilibs.common / .mybatis / .redis）改写到借用工程；
// BOM 走上面 subprojects{} 的平台注入分支，不经过坐标解析；
if (familyColdSource) {
    allprojects {
        configurations.all {
            resolutionStrategy.dependencySubstitution {
                substitute(module("tech.zhenbei:unilibs-common")).using(project(":unilibs-common"))


            }
        }
    }
}

// Boundary regression guard: product contracts and concrete application adapters stay in hosts.
val verifyIamBoundaries = tasks.register("verifyIamBoundaries") {
    group = "verification"
    description = "Enforce neutral IAM contracts, local dependency direction, and persistence/schema ownership"
    doLast {
        check(findProject(":unilibs-iam-local-api") == null) {
            "Local engine contracts belong to unilibs-iam-api; do not restore a separate local-api module"
        }
        val publicApi = project(":unilibs-iam-api")
        check(!publicApi.file("src/main/kotlin/tech/zhenbei/unilibs/iam/local").exists()) {
            "iam-api must contain mode-independent contracts only; local storage and mechanisms belong to local-biz"
        }
        publicApi.fileTree("src/main").matching { include("**/*.kt", "**/*.java") }.files.forEach { source ->
            check(!Regex("(?m)^(import|package) tech\\.zhenbei\\.unilibs\\.iam\\.local(?:[.;\\s]|$)")
                .containsMatchIn(source.readText())) {
                "Public IAM contract depends on the local engine: $source"
            }
        }
        val forbiddenImports =
            Regex("(?m)^import (com\\.baomidou|org\\.jooq|jakarta\\.persistence|jakarta\\.servlet|org\\.springframework\\.(http|web)|cz\\.jirutka)")
        val forbiddenTypes =
            Regex("\\b(LocalPermissionCodes|PlatformFixedRole|BackendTier|LoginUserContext|IamIdentityEntity|StaffProfile|StaffRef|OrgStaffRelationEntity)\\b")
        val allowedProjects = mapOf(
            "unilibs-iam-api" to emptySet<String>(),
            "unilibs-iam-local-biz" to setOf("unilibs-iam-api"),
            "unilibs-iam-local-spring-boot-starter" to setOf("unilibs-iam-local-biz"),
        )
        subprojects.forEach { module ->
            listOf("api", "implementation", "compileOnly", "runtimeOnly").forEach { name ->
                check(module.configurations.findByName(name)?.dependencies.orEmpty().none {
                    it.name == "unilibs-iam-local-api"
                }) { "${module.name} depends on retired unilibs-iam-local-api" }
            }
            allowedProjects[module.name]?.let { allowed ->
                listOf("api", "implementation", "compileOnly", "runtimeOnly").forEach { name ->
                    module.configurations.findByName(name)?.dependencies?.forEach { dependency ->
                        if (dependency.name.startsWith("unilibs-iam-")) {
                            check(dependency.name in allowed) {
                                "IAM dependency direction violation: ${module.name} -> ${dependency.name}"
                            }
                        }
                    }
                }
            }
            module.fileTree("src/main").matching { include("**/*.java", "**/*.kt") }.files.forEach { source ->
                val code = source.readText().replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
                val isSpringAssembly = module.name == "unilibs-iam-local-spring-boot-starter"
                if (!isSpringAssembly) {
                    // 2026-10-21 local-mybatis 退役后，除 starter 外任何模块零 Spring import
                    val springImports = Regex("(?m)^import (org\\.springframework\\.[\\w.]+)").findAll(code)
                    springImports.forEach { match ->
                        check(false) {
                            "IAM core depends on Spring outside the starter assembly: $source (${match.groupValues[1]})"
                        }
                    }
                }
                check(!forbiddenImports.containsMatchIn(code) && !forbiddenTypes.containsMatchIn(code)) {
                    "IAM library boundary violation: ${source.relativeTo(rootDir)}"
                }
            }
            val neutral = module.name in setOf("unilibs-iam-api", "unilibs-iam-local-biz")
            if (neutral) {
                listOf("api", "implementation", "runtimeOnly").forEach { configuration ->
                    module.configurations.findByName(configuration)?.dependencies?.forEach { dependency ->
                        check(dependency.name != "unilibs-iam-local-spring-boot-starter") {
                            "Neutral IAM layer depends on a concrete integration: ${module.name} -> ${dependency.name}"
                        }
                    }
                }
            }
            val forbiddenModules = setOf(
                "unilibs-iam-local-api",
                "spring-web",
                "spring-webmvc",
                "spring-security-web",
                "mybatis",
                "mybatis-plus-core",
                "jooq",
                "jakarta.servlet-api",
                "rsql-parser"
            )
            val runtime = module.configurations.findByName("runtimeClasspath")
            runtime?.resolvedConfiguration?.resolvedArtifacts?.forEach { artifact ->
                if (neutral) {
                    val group = artifact.moduleVersion.id.group
                    check(
                        !group.startsWith("org.springframework") && !group.startsWith("org.mybatis") && !group.startsWith(
                            "com.baomidou"
                        )
                    ) {
                        "Neutral IAM layer leaks framework dependency: ${module.name} -> ${artifact.moduleVersion.id}"
                    }
                }
                check(artifact.name !in forbiddenModules) { "${module.name} leaks runtime dependency ${artifact.moduleVersion.id}" }
            }
            // 2026-10-21 定标：库不再携带任何 schema/迁移资源（local-mybatis 随默认存储一起退役，表映射归业务层）
            check(
                module.fileTree("src/main/resources").matching { include("**/db/changelog/**", "**/*.sql") }.isEmpty
            ) {
                "IAM library modules must not carry database schema resources: ${module.name}"
            }
        }
    }
}
val verifyIamServiceKotlin = tasks.register("verifyIamServiceKotlin") {
    group = "verification"
    description = "Keep all Local IAM production, test, and fixture sources in Kotlin"
    doLast {
        val kotlinModules = subprojects.filter { it.name.startsWith("unilibs-iam-local-") }
        kotlinModules.forEach { module ->
            check(module.fileTree("src").matching { include("**/*.java") }.isEmpty) {
                "${module.name} sources must all be Kotlin, including tests and fixtures"
            }
        }
        check(project(":unilibs-iam-api").fileTree("src").matching {
            include("**/tech/zhenbei/unilibs/iam/local/**/*.java")
        }.isEmpty) { "Local engine contracts in unilibs-iam-api must remain Kotlin" }
    }
}
subprojects {
    tasks.matching { it.name == "check" || it.name == "test" }.configureEach {
        dependsOn(verifyIamBoundaries, verifyIamServiceKotlin)
    }
}
