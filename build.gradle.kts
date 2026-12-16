plugins {
    jacoco
    id("com.android.application") version "9.4.0" apply false
    id("com.android.library") version "9.4.0" apply false
    kotlin("jvm") version "2.4.10" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.10" apply false
    id("com.google.devtools.ksp") version "2.3.12" apply false
    id("com.google.dagger.hilt.android") version "2.60.1" apply false
}
tasks.register<Exec>("verifyArchitecture") { commandLine("node", "tooling/android/verify-architecture.cjs") }
tasks.register<Exec>("verifyLocalization") { commandLine("node", "tooling/android/localization.cjs") }
tasks.named("verifyArchitecture") { dependsOn("verifyLocalization") }

tasks.register<Exec>("verifyContentPublication") { commandLine("node", "tooling/android/content-approval.cjs") }

jacoco { toolVersion="0.8.14" }
tasks.register<JacocoReport>("coreCoverage") {
 dependsOn(":domain:test",":application:test")
 executionData(file("domain/build/jacoco/test.exec"),file("application/build/jacoco/test.exec"))
 classDirectories.setFrom(files("domain/build/classes/kotlin/main","application/build/classes/kotlin/main"))
 sourceDirectories.setFrom(files("domain/src/main/kotlin","application/src/main/kotlin"))
 reports { xml.required.set(true); html.required.set(true) }
}

tasks.register<JacocoCoverageVerification>("verifyCoreCoverage") {
 dependsOn("coreCoverage")
 executionData(file("domain/build/jacoco/test.exec"),file("application/build/jacoco/test.exec"))
 classDirectories.setFrom(files("domain/build/classes/kotlin/main","application/build/classes/kotlin/main"))
 violationRules { rule { limit { counter="LINE";minimum="0.95".toBigDecimal() };limit { counter="BRANCH";minimum="0.90".toBigDecimal() } } }
}
