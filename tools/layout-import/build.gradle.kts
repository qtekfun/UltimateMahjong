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
    mainClass.set("com.qtekfun.ultimatemahjong.tools.layoutimport.MainKt")
}

dependencies {
    implementation(project(":engine"))

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotest.assertions)
    testImplementation(libs.kotlinx.serialization.json)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.named<JavaExec>("run") {
    // Relative paths in --args are resolved from the repository root.
    workingDir = rootDir
}

tasks.test {
    useJUnitPlatform()
    // The committed assets and the engine's layout fixtures are inputs of the consistency test.
    systemProperty("repository.root", rootDir.path)
    inputs.dir(rootProject.file("app/src/main/assets/layouts/classic"))
    inputs.dir(rootProject.file("engine/src/test/resources/kmahjongg"))
}
