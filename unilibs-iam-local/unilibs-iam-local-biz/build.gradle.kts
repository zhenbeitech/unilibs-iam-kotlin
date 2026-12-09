plugins {
    `java-library`
    `maven-publish`
    kotlin("jvm")
}

dependencies {
    api(project(":unilibs-iam-api"))
    implementation(libs.slf4j.api)
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.4.0")

    // 菜单目录 provider TCK（provider ownership Phase 1）：默认服务跑同一组契约向量
    testImplementation(testFixtures(project(":unilibs-iam-api")))
}
