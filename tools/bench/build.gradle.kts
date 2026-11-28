// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("com.qtekfun.ultimatemahjong.tools.bench.MainKt")
}

dependencies {
    implementation(project(":engine"))

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotest.assertions)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.named<JavaExec>("run") {
    // Relative paths in --args are resolved from the repository root.
    workingDir = rootDir
}

tasks.test {
    useJUnitPlatform()
}
