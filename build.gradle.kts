// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

plugins {
    base
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    // Puts the pinned Compose compiler on the classpath; Android modules use the Kotlin support built into AGP.
    alias(libs.plugins.kotlin.compose) apply false
}
