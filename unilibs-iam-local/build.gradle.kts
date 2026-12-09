plugins { base }

description = "Local IAM build aggregate (no runtime artifact)"

val localModules = listOf("biz", "spring-boot-starter")
tasks.named("assemble") { dependsOn(localModules.map { ":unilibs-iam-local-$it:assemble" }) }
tasks.named("check") { dependsOn(localModules.map { ":unilibs-iam-local-$it:check" }) }
