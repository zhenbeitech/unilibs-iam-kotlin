# unilibs-iam-kotlin

> Part of the [unilibs](https://github.com/zhenbeitech) family.

IAM kit for JVM applications: a set of mode-independent contracts (`unilibs-iam-api`),
a pure-Kotlin local engine (`unilibs-iam-local-biz`), and a Spring Boot assembly layer
(`unilibs-iam-local-spring-boot-starter`).

The library owns neutral domain contracts, engine flows, and assembly mechanics.
It is business-agnostic: product permission catalogs, HTTP APIs, persistence
mappings, and tenant-specific rules stay in the consuming application (the "host").
The library carries no schema/SQL resources and does not bind to any ORM — hosts
implement the storage ports (the `local.*` packages and `IamUnitOfWork`) with their
own persistence stack.

## Modules

| Module | Artifact | Description |
|---|---|---|
| `unilibs-iam-api` | `tech.zhenbei:unilibs-iam-api` | Mode-independent contracts: subject / authn / authz / identity / org / machine / menu / tool use-case contracts, host identity-projection and transaction ports, plus TCK contract test fixtures (`test-fixtures` artifact) |
| `unilibs-iam-local` | — (no jar) | Aggregation-only parent for the local engine modules |
| `unilibs-iam-local-biz` | `tech.zhenbei:unilibs-iam-local-biz` | Local IAM engine: identity registry/directory, org & membership, roles and permissions, machine identities, authentication/challenge/MFA/session flows, TOTP — pure Kotlin, zero Spring/ORM |
| `unilibs-iam-local-spring-boot-starter` | `tech.zhenbei:unilibs-iam-local-spring-boot-starter` | Spring Boot auto-configuration, `SpringIamUnitOfWork` transaction bridge, BCrypt password hasher, admin bootstrap |

Dependency direction: `local-spring-boot-starter` → `local-biz` → `iam-api`.
Boundary guards (`verifyIamBoundaries`, `verifyIamServiceKotlin`) run on every
`check`/`test` and enforce neutral contracts, dependency direction, persistence/schema
ownership, and Kotlin-only local sources.

## Usage

Applications consume the contracts plus the starter; the engine flows come along
transitively, and the host implements the storage ports with its own persistence stack:

```kotlin
dependencies {
    // Neutral contracts (types, use-case services, ports)
    implementation("tech.zhenbei:unilibs-iam-api")

    // Local engine + Spring Boot assembly (starter pulls in unilibs-iam-local-biz)
    implementation("tech.zhenbei:unilibs-iam-local-spring-boot-starter")
}
```

Versions are managed through the family version catalog / BOM
(`tech.zhenbei:unilibs-dependencies`); the catalog version is pinned in
`settings.gradle.kts` (`familyCatalogVersion`).

Requirements: Java 21+ (Kotlin/JVM toolchain), Spring Boot for the starter module only.
Build and verify with the Gradle wrapper:

```bash
./gradlew build                  # compile + tests + boundary guards
./gradlew test
./gradlew publishAllToMavenLocal # publish all leaf artifacts to the local Maven repo
```

## License

Licensed under the [Apache License 2.0](LICENSE).
