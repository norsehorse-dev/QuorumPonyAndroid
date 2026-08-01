// SPDX-License-Identifier: Apache-2.0
//
// QuorumPonyCore — pure-JVM Kotlin port of the Swift core. No Android
// dependencies, so the crypto can be tested on any machine with `java`.
// The committed test_vectors.json is the same file the Swift core and the
// Python reference (qpref.py) verify against; byte-for-byte agreement there
// is what makes this port a verification exercise rather than a re-derivation.
//
plugins {
    alias(libs.plugins.kotlin.jvm)
}

// No java toolchain block: F-Droid's build servers don't allow Gradle
// toolchain auto-provisioning. Target 17 bytecode with whatever JDK runs
// Gradle instead.
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation(libs.junit)
}

tasks.test {
    useJUnit()
    testLogging {
        events("passed", "failed", "skipped")
    }
}
