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
}
