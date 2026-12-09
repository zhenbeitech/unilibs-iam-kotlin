plugins {
    `java-library`
    kotlin("jvm")
    // L0 TCK 契约基类载体：abstract 契约测试基类在 src/testFixtures，
    // local 引擎（starter 内进程内）与外部 IAM 适配（服务级）两行各继承跑绿 =「标准达标」
    `java-test-fixtures`
    `maven-publish`
}

description = "IAM contracts, local engine ports, neutral models, capabilities and behavior TCK"

dependencies {

    // 枚举出网 JSON 绑定注解（@JsonValue/@JsonCreator，AuthenticationMethod/PrincipalType/
    // DataScope/AssignSubjectType 等）——Jackson 2 线
    compileOnly(libs.jackson2.annotations)

    // ================== test ==================
    // DataScopeTest：@JsonValue/@JsonCreator 出入网 JSON 形状断言（Jackson 2 线）
    // spring-test / assertj / junit 由根工程的 spring-boot-starter-test 基线提供
    testImplementation(libs.jackson.databind)

    // ================== test fixtures（TCK 契约基类）==================
    // fixtures 不继承 testImplementation/testCompileOnly，测试依赖须显式补齐；
    // 版本由根 BOM（unilibs-dependencies → spring-boot-dependencies）管理，无需写版本
    testFixturesImplementation(libs.junit.jupiter)
    testFixturesImplementation(libs.assertj.core)
}
