plugins {
    `java-library`
    `maven-publish`
    kotlin("jvm")
    kotlin("plugin.spring")
}

description =
    "Local IAM Spring Boot integration, transactions and password hashing; persistence selected by application"

dependencies {
    api(project(":unilibs-iam-local-biz"))
    compileOnly("org.springframework:spring-tx")
    implementation("org.springframework.security:spring-security-crypto")
    implementation(libs.slf4j.api)
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.4.0")
}
